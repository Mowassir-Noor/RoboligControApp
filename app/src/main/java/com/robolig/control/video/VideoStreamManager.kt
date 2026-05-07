package com.robolig.control.video

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class VideoStreamManager {

    companion object {
        private const val DEFAULT_STREAM_URL = "http://192.168.49.1:8080/video"
        private const val CONNECT_TIMEOUT_MS = 5000L
        private const val READ_TIMEOUT_MS = 10000L
        private const val MJPEG_BOUNDARY = "--boundarydonotcross"
        private const val RECONNECT_DELAY_MS = 2000L
        private const val FPS_CALC_INTERVAL_MS = 1000L
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val client = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var streamJob: Job? = null
    private var currentUrl = DEFAULT_STREAM_URL

    // State flows
    private val _frameBitmap = MutableStateFlow<Bitmap?>(null)
    val frameBitmap: StateFlow<Bitmap?> = _frameBitmap.asStateFlow()

    private val _streamState = MutableStateFlow<VideoStreamStatus>(VideoStreamStatus.Disconnected)
    val streamState: StateFlow<VideoStreamStatus> = _streamState.asStateFlow()

    private val _fps = MutableStateFlow(0)
    val fps: StateFlow<Int> = _fps.asStateFlow()

    private val _bitrate = MutableStateFlow(0)
    val bitrate: StateFlow<Int> = _bitrate.asStateFlow()

    private val _reconnectAttempts = MutableStateFlow(0)
    val reconnectAttempts: StateFlow<Int> = _reconnectAttempts.asStateFlow()

    // Metrics
    private val frameCounter = AtomicInteger(0)
    private val byteCounter = AtomicLong(0)
    private var lastFpsCalcTime = 0L

    fun startStream(url: String = currentUrl) {
        currentUrl = url
        stopStream()

        _streamState.value = VideoStreamStatus.Connecting

        streamJob = scope.launch {
            connectAndStream(url)
        }
    }

    fun stopStream() {
        streamJob?.cancel()
        streamJob = null
        _streamState.value = VideoStreamStatus.Disconnected
        _fps.value = 0
        _bitrate.value = 0
        frameCounter.set(0)
        byteCounter.set(0)
    }

    fun cleanup() {
        stopStream()
        scope.cancel()
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    private suspend fun connectAndStream(url: String) {
        while (scope.isActive) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "multipart/x-mixed-replace; boundary=$MJPEG_BOUNDARY")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }

                    _streamState.value = VideoStreamStatus.Streaming
                    _reconnectAttempts.value = 0

                    val stream = response.body?.byteStream()
                        ?: throw IOException("No response body")

                    val bufferedStream = BufferedInputStream(stream, 65536)
                    readMjpegStream(bufferedStream)
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                handleStreamError("Connection timeout: ${e.message}")
            } catch (e: IOException) {
                handleStreamError("Stream error: ${e.message}")
            } catch (e: Exception) {
                handleStreamError("Unexpected error: ${e.message}")
            }

            // Reconnect delay
            delay(RECONNECT_DELAY_MS)
        }
    }

    private suspend fun readMjpegStream(stream: BufferedInputStream) {
        val buffer = ByteArray(8192)
        val imageBuffer = mutableListOf<Byte>()
        var lastByte: Int = -1

        while (scope.isActive) {
            val bytesRead = stream.read(buffer)
            if (bytesRead == -1) break

            byteCounter.addAndGet(bytesRead.toLong())

            for (i in 0 until bytesRead) {
                val currentByte = buffer[i].toInt() and 0xFF

                // Look for JPEG SOI marker (0xFFD8)
                if (lastByte == 0xFF && currentByte == 0xD8) {
                    imageBuffer.clear()
                    imageBuffer.add(0xFF.toByte())
                    imageBuffer.add(0xD8.toByte())
                }
                // Look for JPEG EOI marker (0xFFD9)
                else if (lastByte == 0xFF && currentByte == 0xD9 && imageBuffer.isNotEmpty()) {
                    imageBuffer.add(0xD9.toByte())
                    processFrame(imageBuffer.toByteArray())
                    imageBuffer.clear()
                }
                else if (imageBuffer.isNotEmpty()) {
                    imageBuffer.add(currentByte.toByte())
                }

                lastByte = currentByte
            }

            // Update metrics
            updateMetrics()
        }
    }

    private suspend fun processFrame(jpegData: ByteArray) {
        withContext(Dispatchers.Default) {
            try {
                val bitmap = BitmapFactory.decodeByteArray(jpegData, 0, jpegData.size)
                if (bitmap != null) {
                    _frameBitmap.value = bitmap
                    frameCounter.incrementAndGet()
                }
            } catch (e: Exception) {
                // Frame decode error - continue
            }
        }
    }

    private fun updateMetrics() {
        val now = System.currentTimeMillis()
        if (now - lastFpsCalcTime >= FPS_CALC_INTERVAL_MS) {
            val frames = frameCounter.getAndSet(0)
            val bytes = byteCounter.getAndSet(0)

            _fps.value = frames
            _bitrate.value = ((bytes * 8) / 1000).toInt() // kbps

            lastFpsCalcTime = now
        }
    }

    private suspend fun handleStreamError(message: String) {
        _streamState.value = VideoStreamStatus.Error(message)
        _reconnectAttempts.incrementAndGet()
        delay(RECONNECT_DELAY_MS)
    }

    fun isStreaming(): Boolean {
        return _streamState.value is VideoStreamStatus.Streaming
    }
}

sealed class VideoStreamStatus {
    object Disconnected : VideoStreamStatus()
    object Connecting : VideoStreamStatus()
    object Streaming : VideoStreamStatus()
    data class Error(val message: String) : VideoStreamStatus()
}

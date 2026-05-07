package com.robolig.control.data.repository

import com.robolig.control.domain.model.ArmState
import com.robolig.control.domain.model.ConnectionState
import com.robolig.control.domain.model.PTZState
import com.robolig.control.domain.model.SafetyState
import com.robolig.control.domain.model.TelemetryData
import com.robolig.control.domain.model.VehicleState
import com.robolig.control.domain.model.VideoStreamState
import com.robolig.control.packets.PacketProtocol
import com.robolig.control.packets.TelemetryData as PacketTelemetryData
import com.robolig.control.usb.UsbConnectionState
import com.robolig.control.usb.UsbSerialManager
import com.robolig.control.video.VideoStreamManager
import com.robolig.control.video.VideoStreamStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(FlowPreview::class)
@Singleton
class RobotRepository @Inject constructor(
    private val usbManager: UsbSerialManager,
    private val videoManager: VideoStreamManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Robot State Flows
    private val _vehicleState = MutableStateFlow(VehicleState())
    val vehicleState: StateFlow<VehicleState> = _vehicleState.asStateFlow()

    private val _armState = MutableStateFlow(ArmState())
    val armState: StateFlow<ArmState> = _armState.asStateFlow()

    private val _ptzState = MutableStateFlow(PTZState())
    val ptzState: StateFlow<PTZState> = _ptzState.asStateFlow()

    private val _telemetryData = MutableStateFlow<TelemetryData?>(null)
    val telemetryData: StateFlow<TelemetryData?> = _telemetryData.asStateFlow()

    private val _safetyState = MutableStateFlow(SafetyState())
    val safetyState: StateFlow<SafetyState> = _safetyState.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState())
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _videoStreamState = MutableStateFlow(VideoStreamState())
    val videoStreamState: StateFlow<VideoStreamState> = _videoStreamState.asStateFlow()

    // Combined UI state
    val systemStatus: Flow<SystemStatus> = combine(
        connectionState,
        safetyState,
        videoStreamState
    ) { conn, safety, video ->
        SystemStatus(
            isConnected = conn.isConnected,
            isSafe = safety.isSystemSafe,
            isStreaming = video.isStreaming,
            hasError = conn.errorMessage != null || video.error != null
        )
    }.flowOn(Dispatchers.Default)

    init {
        initializeCollectors()
        startControlLoop()
        startTelemetryLoop()
        startVideoLoop()
    }

    private fun initializeCollectors() {
        // USB Connection State
        scope.launch {
            usbManager.connectionState.collect { usbState ->
                _connectionState.value = when (usbState) {
                    is UsbConnectionState.Connected -> ConnectionState(
                        isConnected = true,
                        isConnecting = false,
                        connectionType = ConnectionState.ConnectionType.USB
                    )
                    is UsbConnectionState.Connecting -> ConnectionState(
                        isConnected = false,
                        isConnecting = true
                    )
                    is UsbConnectionState.Error -> ConnectionState(
                        isConnected = false,
                        isConnecting = false,
                        errorMessage = usbState.message
                    )
                    else -> ConnectionState(isConnected = false)
                }
            }
        }

        // Received Data Processing
        scope.launch {
            usbManager.receivedData
                .filter { it != null }
                .collect { data ->
                    data?.let { processReceivedPacket(it) }
                }
        }

        // Video State
        scope.launch {
            videoManager.streamState.collect { status ->
                _videoStreamState.value = when (status) {
                    is VideoStreamStatus.Streaming -> _videoStreamState.value.copy(
                        isStreaming = true,
                        error = null
                    )
                    is VideoStreamStatus.Error -> _videoStreamState.value.copy(
                        isStreaming = false,
                        error = status.message
                    )
                    else -> _videoStreamState.value.copy(isStreaming = false)
                }
            }
        }

        scope.launch {
            videoManager.fps.collect { fps ->
                _videoStreamState.value = _videoStreamState.value.copy(fps = fps)
            }
        }

        scope.launch {
            videoManager.bitrate.collect { bitrate ->
                _videoStreamState.value = _videoStreamState.value.copy(bitrate = bitrate)
            }
        }
    }

    private fun startControlLoop() {
        scope.launch {
            // 60Hz control update rate
            while (isActive) {
                if (_connectionState.value.isConnected && _safetyState.value.isSystemSafe) {
                    sendVehicleControl()
                }
                delay(16) // ~60Hz
            }
        }

        scope.launch {
            // Arm control at 30Hz
            while (isActive) {
                if (_connectionState.value.isConnected && _safetyState.value.isSystemSafe) {
                    sendArmControl()
                    sendPTZControl()
                }
                delay(33) // ~30Hz
            }
        }
    }

    private fun startTelemetryLoop() {
        scope.launch {
            // Request telemetry at 10Hz
            while (isActive) {
                if (_connectionState.value.isConnected) {
                    usbManager.sendPacket(PacketProtocol.createTelemetryRequestPacket())
                }
                delay(100)
            }
        }

        scope.launch {
            // Watchdog check
            while (isActive) {
                val safety = _safetyState.value
                val timeSinceHeartbeat = System.currentTimeMillis() - safety.lastHeartbeatReceived

                if (safety.lastHeartbeatReceived > 0 && timeSinceHeartbeat > safety.watchdogTimeoutMs) {
                    _safetyState.value = safety.copy(isWatchdogTriggered = true)
                    triggerEmergencyStop()
                }
                delay(500)
            }
        }
    }

    private fun startVideoLoop() {
        videoManager.startStream()
    }

    private fun processReceivedPacket(data: ByteArray) {
        if (data.size != PacketProtocol.PACKET_SIZE) return
        if (!PacketProtocol.verifyChecksum(data)) {
            _safetyState.value = _safetyState.value.copy(
                packetErrors = _safetyState.value.packetErrors + 1
            )
            return
        }

        val packetType = PacketProtocol.getPacketType(data)

        when (packetType) {
            PacketProtocol.TYPE_TELEMETRY_RESPONSE -> {
                PacketProtocol.parseTelemetryPacket(data)?.let { telemetry ->
                    _telemetryData.value = telemetry
                    _safetyState.value = _safetyState.value.copy(
                        lastHeartbeatReceived = System.currentTimeMillis(),
                        isWatchdogTriggered = false
                    )
                }
            }
            PacketProtocol.TYPE_HEARTBEAT -> {
                _safetyState.value = _safetyState.value.copy(
                    lastHeartbeatReceived = System.currentTimeMillis()
                )
            }
        }
    }

    private fun sendVehicleControl() {
        val state = _vehicleState.value
        val packet = PacketProtocol.createVehicleControlPacket(
            throttle = (state.throttle * 1000).toInt(),
            steering = (state.steering * 1000).toInt(),
            reverse = state.isReversing,
            brake = state.isBraking,
            boost = state.isBoostActive
        )
        usbManager.sendPacket(packet)
    }

    private fun sendArmControl() {
        val state = _armState.value
        if (state.isLocked) return

        val packet = PacketProtocol.createArmControlPacket(
            baseRotation = state.baseRotation.toInt(),
            shoulder = state.shoulderAngle.toInt(),
            elbow = state.elbowAngle.toInt(),
            wristPitch = state.wristPitch.toInt(),
            wristRoll = state.wristRoll.toInt(),
            gripper = state.gripperOpening.toInt(),
            precisionMode = state.isPrecisionMode,
            holdPosition = state.isHolding
        )
        usbManager.sendPacket(packet)
    }

    private fun sendPTZControl() {
        val state = _ptzState.value
        val packet = PacketProtocol.createPTZControlPacket(
            pan = (state.pan * 1000).toInt(),
            tilt = (state.tilt * 1000).toInt(),
            zoom = (state.zoom * 100).toInt(),
            center = state.isCentering
        )
        usbManager.sendPacket(packet)

        // Reset centering flag after sending
        if (state.isCentering) {
            _ptzState.value = state.copy(isCentering = false)
        }
    }

    // Public API for UI
    fun updateVehicleControl(throttle: Float, steering: Float) {
        val clampedThrottle = throttle.coerceIn(-1f, 1f)
        val clampedSteering = steering.coerceIn(-1f, 1f)

        _vehicleState.value = _vehicleState.value.copy(
            throttle = clampedThrottle,
            steering = clampedSteering,
            isReversing = clampedThrottle < 0,
            direction = when {
                clampedThrottle > 0.1f -> VehicleState.Direction.FORWARD
                clampedThrottle < -0.1f -> VehicleState.Direction.BACKWARD
                clampedSteering > 0.2f -> VehicleState.Direction.RIGHT
                clampedSteering < -0.2f -> VehicleState.Direction.LEFT
                else -> VehicleState.Direction.STOPPED
            }
        )
    }

    fun setVehicleBoost(active: Boolean) {
        _vehicleState.value = _vehicleState.value.copy(isBoostActive = active)
    }

    fun setVehicleBrake(active: Boolean) {
        _vehicleState.value = _vehicleState.value.copy(isBraking = active)
    }

    fun updateArmControl(
        baseRotation: Float? = null,
        shoulder: Float? = null,
        elbow: Float? = null,
        wristPitch: Float? = null,
        wristRoll: Float? = null,
        gripper: Float? = null
    ) {
        val current = _armState.value
        _armState.value = current.copy(
            baseRotation = baseRotation?.coerceIn(0f, 180f) ?: current.baseRotation,
            shoulderAngle = shoulder?.coerceIn(0f, 180f) ?: current.shoulderAngle,
            elbowAngle = elbow?.coerceIn(0f, 180f) ?: current.elbowAngle,
            wristPitch = wristPitch?.coerceIn(0f, 180f) ?: current.wristPitch,
            wristRoll = wristRoll?.coerceIn(0f, 180f) ?: current.wristRoll,
            gripperOpening = gripper?.coerceIn(0f, 100f) ?: current.gripperOpening
        )
    }

    fun setArmPrecisionMode(enabled: Boolean) {
        _armState.value = _armState.value.copy(isPrecisionMode = enabled)
    }

    fun setArmLock(locked: Boolean) {
        _armState.value = _armState.value.copy(isLocked = locked)
    }

    fun applyArmPreset(preset: ArmPreset) {
        _armState.value = when (preset) {
            ArmPreset.HOME -> ArmState.HOME_POSITION
            ArmPreset.PICK -> ArmState.PICK_POSITION
            ArmPreset.PLACE -> ArmState.PLACE_POSITION
        }
    }

    fun updatePTZControl(pan: Float, tilt: Float, zoom: Float = 0f) {
        _ptzState.value = _ptzState.value.copy(
            pan = pan.coerceIn(-1f, 1f),
            tilt = tilt.coerceIn(-1f, 1f),
            zoom = zoom.coerceIn(0f, 1f)
        )
    }

    fun centerPTZ() {
        _ptzState.value = _ptzState.value.copy(isCentering = true)
    }

    fun triggerEmergencyStop() {
        _safetyState.value = _safetyState.value.copy(
            isEmergencyStopActive = true,
            isVehicleLocked = true,
            isArmLocked = true
        )
        _vehicleState.value = VehicleState()
        usbManager.sendEmergencyStop()
    }

    fun resetEmergencyStop() {
        _safetyState.value = _safetyState.value.copy(
            isEmergencyStopActive = false,
            isVehicleLocked = false,
            isArmLocked = false
        )
    }

    fun getVideoFrame(): StateFlow<android.graphics.Bitmap?> = videoManager.frameBitmap

    fun cleanup() {
        videoManager.cleanup()
        usbManager.cleanup()
        scope.cancel()
    }
}

data class SystemStatus(
    val isConnected: Boolean,
    val isSafe: Boolean,
    val isStreaming: Boolean,
    val hasError: Boolean
)

enum class ArmPreset {
    HOME, PICK, PLACE
}

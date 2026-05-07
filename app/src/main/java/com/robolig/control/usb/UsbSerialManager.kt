package com.robolig.control.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.os.Build
import com.hoho.android.usbserial.driver.UsbSerialDriver
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import com.robolig.control.packets.PacketProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.concurrent.Executors

class UsbSerialManager(private val context: Context) {

    companion object {
        private const val ACTION_USB_PERMISSION = "com.robolig.control.USB_PERMISSION"
        private const val BAUD_RATE = 115200
        private const val HEARTBEAT_INTERVAL = 500L // ms
        private const val RECONNECT_DELAY = 2000L
    }

    private val usbManager: UsbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val executor = Executors.newSingleThreadExecutor()

    private var serialDriver: UsbSerialDriver? = null
    private var serialPort: UsbSerialPort? = null
    private var serialConnection: UsbDeviceConnection? = null
    private var ioManager: SerialInputOutputManager? = null

    private val _connectionState = MutableStateFlow<UsbConnectionState>(UsbConnectionState.Disconnected)
    val connectionState: StateFlow<UsbConnectionState> = _connectionState.asStateFlow()

    private val _receivedData = MutableStateFlow<ByteArray?>(null)
    val receivedData: StateFlow<ByteArray?> = _receivedData.asStateFlow()

    private val permissionIntent: PendingIntent by lazy {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_IMMUTABLE
        } else {
            0
        }
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(ACTION_USB_PERMISSION),
            flags
        )
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    synchronized(this) {
                        val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                        if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                            device?.let { connectToDevice(it) }
                        } else {
                            _connectionState.value = UsbConnectionState.Error("USB permission denied")
                        }
                    }
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                    device?.let { checkAndRequestPermission(it) }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                    if (device == serialDriver?.device) {
                        disconnect()
                    }
                }
            }
        }
    }

    fun initialize() {
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        context.registerReceiver(usbReceiver, filter)

        // Check for existing connected devices
        findAndConnectDevice()
    }

    fun cleanup() {
        disconnect()
        try {
            context.unregisterReceiver(usbReceiver)
        } catch (_: IllegalArgumentException) {}
        scope.cancel()
        executor.shutdown()
    }

    private fun findAndConnectDevice() {
        val availableDrivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)

        if (availableDrivers.isEmpty()) {
            _connectionState.value = UsbConnectionState.Error("No USB devices found")
            return
        }

        // Prefer Deneyap Mini v2 (Arduino), but accept any CDC device
        val preferredDriver = availableDrivers.find { driver ->
            driver.device.vendorId == 0x2341 || // Arduino
            driver.device.vendorId == 0x1A86 ||  // CH340
            driver.device.vendorId == 0x10C4     // CP210x
        } ?: availableDrivers.first()

        checkAndRequestPermission(preferredDriver.device)
    }

    private fun checkAndRequestPermission(device: UsbDevice) {
        if (usbManager.hasPermission(device)) {
            connectToDevice(device)
        } else {
            usbManager.requestPermission(device, permissionIntent)
        }
    }

    private fun connectToDevice(device: UsbDevice) {
        _connectionState.value = UsbConnectionState.Connecting

        scope.launch {
            try {
                val driver = UsbSerialProber.getDefaultProber().probeDevice(device)
                    ?: throw IOException("No driver for device")

                serialDriver = driver
                val connection = usbManager.openDevice(device)
                    ?: throw IOException("Failed to open USB device")

                serialConnection = connection
                val port = driver.ports.firstOrNull()
                    ?: throw IOException("No serial ports available")

                serialPort = port

                port.open(connection)
                port.setParameters(BAUD_RATE, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
                port.dtr = true
                port.rts = true

                setupIoManager(port)

                _connectionState.value = UsbConnectionState.Connected(
                    deviceName = device.productName ?: "Unknown Device",
                    vendorId = device.vendorId,
                    productId = device.productId
                )

                startHeartbeat()

            } catch (e: Exception) {
                _connectionState.value = UsbConnectionState.Error(e.message ?: "Connection failed")
                disconnect()
                delay(RECONNECT_DELAY)
                findAndConnectDevice()
            }
        }
    }

    private fun setupIoManager(port: UsbSerialPort) {
        val listener = object : SerialInputOutputManager.Listener {
            override fun onNewData(data: ByteArray) {
                // Handle received data - expect 32-byte packets
                processReceivedData(data)
            }

            override fun onRunError(e: Exception) {
                _connectionState.value = UsbConnectionState.Error("I/O Error: ${e.message}")
                scope.launch {
                    disconnect()
                    delay(RECONNECT_DELAY)
                    findAndConnectDevice()
                }
            }
        }

        ioManager = SerialInputOutputManager(port, listener).apply {
            readTimeout = 100
        }
        executor.submit(ioManager)
    }

    private fun processReceivedData(data: ByteArray) {
        // Accumulate data into 32-byte packets
        // For now, emit raw data for higher layers to process
        _receivedData.value = data
    }

    fun sendPacket(packet: ByteArray): Boolean {
        val port = serialPort ?: return false

        return try {
            if (packet.size != PacketProtocol.PACKET_SIZE) {
                throw IllegalArgumentException("Packet must be exactly ${PacketProtocol.PACKET_SIZE} bytes")
            }
            port.write(packet, 50)
            true
        } catch (e: IOException) {
            _connectionState.value = UsbConnectionState.Error("Send failed: ${e.message}")
            false
        }
    }

    fun sendEmergencyStop(): Boolean {
        return sendPacket(PacketProtocol.createEmergencyStopPacket())
    }

    private fun startHeartbeat() {
        scope.launch {
            while (isActive && _connectionState.value is UsbConnectionState.Connected) {
                sendPacket(PacketProtocol.createHeartbeatPacket())
                delay(HEARTBEAT_INTERVAL)
            }
        }
    }

    fun disconnect() {
        ioManager?.stop()
        ioManager = null

        try {
            serialPort?.close()
        } catch (_: IOException) {}
        serialPort = null
        serialConnection = null
        serialDriver = null

        _connectionState.value = UsbConnectionState.Disconnected
    }
}

sealed class UsbConnectionState {
    object Disconnected : UsbConnectionState()
    object Connecting : UsbConnectionState()
    data class Connected(
        val deviceName: String,
        val vendorId: Int,
        val productId: Int
    ) : UsbConnectionState()
    data class Error(val message: String) : UsbConnectionState()
}

package com.robolig.control.packets

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger

/**
 * 32-byte binary packet protocol for Robolig robot control.
 * All packets are EXACTLY 32 bytes for NRF24 compatibility.
 *
 * Packet Structure:
 * [0]     - Header (0xAA)
 * [1]     - Packet Type
 * [2]     - Sequence ID
 * [3]     - Flags
 * [4-27]  - Payload (24 bytes)
 * [28-30] - Timestamp (3 bytes)
 * [31]    - Checksum
 */

object PacketProtocol {
    const val PACKET_SIZE = 32
    const val HEADER_BYTE: Byte = 0xAA.toByte()

    // Packet Types
    const val TYPE_VEHICLE_CONTROL = 0x01.toByte()
    const val TYPE_ARM_CONTROL = 0x02.toByte()
    const val TYPE_PTZ_CONTROL = 0x03.toByte()
    const val TYPE_TELEMETRY_REQUEST = 0x04.toByte()
    const val TYPE_TELEMETRY_RESPONSE = 0x05.toByte()
    const val TYPE_EMERGENCY_STOP = 0x0E.toByte()
    const val TYPE_HEARTBEAT = 0x0F.toByte()
    const val TYPE_CONFIG = 0x10.toByte()

    private val sequenceCounter = AtomicInteger(0)

    @Volatile
    var lastPacketTime = 0L

    fun createVehicleControlPacket(
        throttle: Int,      // -1000 to 1000
        steering: Int,    // -1000 to 1000
        reverse: Boolean = false,
        brake: Boolean = false,
        boost: Boolean = false
    ): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        // Header
        buffer.put(HEADER_BYTE)
        buffer.put(TYPE_VEHICLE_CONTROL)
        buffer.put((sequenceCounter.incrementAndGet() and 0xFF).toByte())

        // Flags
        var flags = 0
        if (reverse) flags = flags or 0x01
        if (brake) flags = flags or 0x02
        if (boost) flags = flags or 0x04
        buffer.put(flags.toByte())

        // Payload - Vehicle Data (24 bytes)
        buffer.putShort(throttle.toShort())
        buffer.putShort(steering.toShort())
        buffer.putShort(0) // Reserved for future use
        buffer.putShort(0) // Reserved for future use

        // Deadzone and sensitivity (0-255)
        buffer.put(10.toByte())  // Throttle deadzone
        buffer.put(10.toByte())  // Steering deadzone
        buffer.put(128.toByte()) // Throttle sensitivity (0.5 = 128/255)
        buffer.put(128.toByte()) // Steering sensitivity

        // Fill remaining payload
        repeat(16) { buffer.put(0.toByte()) }

        // Timestamp (3 bytes - milliseconds/10)
        val timestamp = (System.currentTimeMillis() / 10) and 0xFFFFFF
        buffer.put((timestamp and 0xFF).toByte())
        buffer.put(((timestamp shr 8) and 0xFF).toByte())
        buffer.put(((timestamp shr 16) and 0xFF).toByte())

        // Calculate and insert checksum
        val packetBytes = buffer.array()
        packetBytes[PACKET_SIZE - 1] = calculateChecksum(packetBytes)

        lastPacketTime = System.currentTimeMillis()
        return packetBytes
    }

    fun createArmControlPacket(
        baseRotation: Int,    // 0-180 degrees (servo position)
        shoulder: Int,        // 0-180 degrees
        elbow: Int,           // 0-180 degrees
        wristPitch: Int,      // 0-180 degrees
        wristRoll: Int,       // 0-180 degrees
        gripper: Int,         // 0-100 (0=closed, 100=open)
        precisionMode: Boolean = false,
        holdPosition: Boolean = false
    ): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        // Header
        buffer.put(HEADER_BYTE)
        buffer.put(TYPE_ARM_CONTROL)
        buffer.put((sequenceCounter.incrementAndGet() and 0xFF).toByte())

        // Flags
        var flags = 0
        if (precisionMode) flags = flags or 0x01
        if (holdPosition) flags = flags or 0x02
        buffer.put(flags.toByte())

        // Payload - Arm Data
        buffer.put(baseRotation.toByte())
        buffer.put(shoulder.toByte())
        buffer.put(elbow.toByte())
        buffer.put(wristPitch.toByte())
        buffer.put(wristRoll.toByte())
        buffer.put(gripper.toByte())

        // Reserved for additional servos
        buffer.put(0.toByte())
        buffer.put(0.toByte())

        // Speed limits for each joint (0-255)
        buffer.put(200.toByte()) // Base
        buffer.put(200.toByte()) // Shoulder
        buffer.put(200.toByte()) // Elbow
        buffer.put(255.toByte()) // Wrist pitch (fast)
        buffer.put(255.toByte()) // Wrist roll (fast)
        buffer.put(128.toByte()) // Gripper (medium)

        // Fill remaining
        repeat(14) { buffer.put(0.toByte()) }

        // Timestamp
        val timestamp = (System.currentTimeMillis() / 10) and 0xFFFFFF
        buffer.put((timestamp and 0xFF).toByte())
        buffer.put(((timestamp shr 8) and 0xFF).toByte())
        buffer.put(((timestamp shr 16) and 0xFF).toByte())

        val packetBytes = buffer.array()
        packetBytes[PACKET_SIZE - 1] = calculateChecksum(packetBytes)

        lastPacketTime = System.currentTimeMillis()
        return packetBytes
    }

    fun createPTZControlPacket(
        pan: Int,      // -1000 to 1000 (relative movement)
        tilt: Int,     // -1000 to 1000
        zoom: Int = 0, // 0-100
        center: Boolean = false,
        absolutePositioning: Boolean = false
    ): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        // Header
        buffer.put(HEADER_BYTE)
        buffer.put(TYPE_PTZ_CONTROL)
        buffer.put((sequenceCounter.incrementAndGet() and 0xFF).toByte())

        // Flags
        var flags = 0
        if (center) flags = flags or 0x01
        if (absolutePositioning) flags = flags or 0x02
        buffer.put(flags.toByte())

        // Payload - PTZ Data
        buffer.putShort(pan.toShort())
        buffer.putShort(tilt.toShort())
        buffer.putShort(zoom.toShort())

        // Current absolute angles (for reference, if absolute positioning)
        buffer.putShort(0) // Pan angle
        buffer.putShort(0) // Tilt angle

        // Speed limits
        buffer.put(255.toByte()) // Pan speed max
        buffer.put(255.toByte()) // Tilt speed max
        buffer.put(10.toByte())  // Zoom speed

        // Fill remaining
        repeat(17) { buffer.put(0.toByte()) }

        // Timestamp
        val timestamp = (System.currentTimeMillis() / 10) and 0xFFFFFF
        buffer.put((timestamp and 0xFF).toByte())
        buffer.put(((timestamp shr 8) and 0xFF).toByte())
        buffer.put(((timestamp shr 16) and 0xFF).toByte())

        val packetBytes = buffer.array()
        packetBytes[PACKET_SIZE - 1] = calculateChecksum(packetBytes)

        lastPacketTime = System.currentTimeMillis()
        return packetBytes
    }

    fun createEmergencyStopPacket(
        stopVehicle: Boolean = true,
        stopArm: Boolean = true,
        lockAll: Boolean = true
    ): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        buffer.put(HEADER_BYTE)
        buffer.put(TYPE_EMERGENCY_STOP)
        buffer.put((sequenceCounter.incrementAndGet() and 0xFF).toByte())

        var flags = 0
        if (stopVehicle) flags = flags or 0x01
        if (stopArm) flags = flags or 0x02
        if (lockAll) flags = flags or 0x04
        buffer.put(flags.toByte())

        // Emergency code (for verification)
        buffer.putInt(0xDEADBEEF.toInt())

        // Fill remaining payload
        repeat(20) { buffer.put(0.toByte()) }

        // Timestamp
        val timestamp = (System.currentTimeMillis() / 10) and 0xFFFFFF
        buffer.put((timestamp and 0xFF).toByte())
        buffer.put(((timestamp shr 8) and 0xFF).toByte())
        buffer.put(((timestamp shr 16) and 0xFF).toByte())

        val packetBytes = buffer.array()
        packetBytes[PACKET_SIZE - 1] = calculateChecksum(packetBytes)

        return packetBytes
    }

    fun createHeartbeatPacket(): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        buffer.put(HEADER_BYTE)
        buffer.put(TYPE_HEARTBEAT)
        buffer.put((sequenceCounter.incrementAndGet() and 0xFF).toByte())
        buffer.put(0.toByte()) // Flags

        // Fill payload
        repeat(24) { buffer.put(0.toByte()) }

        // Timestamp
        val timestamp = (System.currentTimeMillis() / 10) and 0xFFFFFF
        buffer.put((timestamp and 0xFF).toByte())
        buffer.put(((timestamp shr 8) and 0xFF).toByte())
        buffer.put(((timestamp shr 16) and 0xFF).toByte())

        val packetBytes = buffer.array()
        packetBytes[PACKET_SIZE - 1] = calculateChecksum(packetBytes)

        return packetBytes
    }

    fun createTelemetryRequestPacket(): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        buffer.put(HEADER_BYTE)
        buffer.put(TYPE_TELEMETRY_REQUEST)
        buffer.put((sequenceCounter.incrementAndGet() and 0xFF).toByte())
        buffer.put(0.toByte())

        repeat(24) { buffer.put(0.toByte()) }

        val timestamp = (System.currentTimeMillis() / 10) and 0xFFFFFF
        buffer.put((timestamp and 0xFF).toByte())
        buffer.put(((timestamp shr 8) and 0xFF).toByte())
        buffer.put(((timestamp shr 16) and 0xFF).toByte())

        val packetBytes = buffer.array()
        packetBytes[PACKET_SIZE - 1] = calculateChecksum(packetBytes)

        return packetBytes
    }

    fun parseTelemetryPacket(data: ByteArray): TelemetryData? {
        if (data.size != PACKET_SIZE) return null
        if (data[0] != HEADER_BYTE) return null
        if (data[1] != TYPE_TELEMETRY_RESPONSE) return null
        if (!verifyChecksum(data)) return null

        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        buffer.position(4) // Skip header, type, seq, flags

        return TelemetryData(
            batteryVoltage = buffer.getShort().toInt() / 100.0,
            batteryPercentage = buffer.get().toInt(),
            motorTemp = buffer.get().toInt(),
            signalStrength = buffer.get().toInt() - 100, // dBm offset
            packetLoss = buffer.get().toInt(),
            speed = buffer.getShort().toInt(),
            armBasePos = buffer.get().toInt(),
            armShoulderPos = buffer.get().toInt(),
            armElbowPos = buffer.get().toInt(),
            cameraPanAngle = buffer.getShort().toInt(),
            cameraTiltAngle = buffer.getShort().toInt(),
            gripperStatus = buffer.get().toInt(),
            robotState = buffer.get().toInt()
        )
    }

    private fun calculateChecksum(data: ByteArray): Byte {
        var sum = 0
        // Sum all bytes except the checksum byte itself
        for (i in 0 until PACKET_SIZE - 1) {
            sum += data[i].toInt() and 0xFF
        }
        return (sum and 0xFF).toByte()
    }

    fun verifyChecksum(data: ByteArray): Boolean {
        if (data.size != PACKET_SIZE) return false
        val calculated = calculateChecksum(data)
        return calculated == data[PACKET_SIZE - 1]
    }

    fun getPacketType(data: ByteArray): Byte {
        return if (data.size >= 2) data[1] else 0
    }
}

data class TelemetryData(
    val batteryVoltage: Double,
    val batteryPercentage: Int,
    val motorTemp: Int,
    val signalStrength: Int,
    val packetLoss: Int,
    val speed: Int,
    val armBasePos: Int,
    val armShoulderPos: Int,
    val armElbowPos: Int,
    val cameraPanAngle: Int,
    val cameraTiltAngle: Int,
    val gripperStatus: Int,
    val robotState: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    val isBatteryLow: Boolean get() = batteryPercentage < 20
    val isTempHigh: Boolean get() = motorTemp > 70
    val isSignalWeak: Boolean get() = signalStrength < -80
    val hasPacketLoss: Boolean get() = packetLoss > 5
}

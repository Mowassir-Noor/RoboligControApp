package com.robolig.control.domain.model

data class VehicleState(
    val throttle: Float = 0f,
    val steering: Float = 0f,
    val isReversing: Boolean = false,
    val isBraking: Boolean = false,
    val isBoostActive: Boolean = false,
    val currentSpeed: Float = 0f,
    val direction: Direction = Direction.STOPPED
) {
    enum class Direction {
        FORWARD, BACKWARD, LEFT, RIGHT, STOPPED
    }
}

data class ArmState(
    val baseRotation: Float = 90f,
    val shoulderAngle: Float = 90f,
    val elbowAngle: Float = 90f,
    val wristPitch: Float = 90f,
    val wristRoll: Float = 90f,
    val gripperOpening: Float = 0f,
    val isPrecisionMode: Boolean = false,
    val isHolding: Boolean = false,
    val isLocked: Boolean = false
) {
    companion object {
        val HOME_POSITION = ArmState(90f, 90f, 90f, 90f, 90f, 0f)
        val PICK_POSITION = ArmState(45f, 135f, 45f, 45f, 90f, 100f)
        val PLACE_POSITION = ArmState(135f, 100f, 90f, 90f, 90f, 100f)
    }
}

data class PTZState(
    val pan: Float = 0f,
    val tilt: Float = 0f,
    val zoom: Float = 0f,
    val absolutePanAngle: Float = 0f,
    val absoluteTiltAngle: Float = 0f,
    val isCentering: Boolean = false
)

data class ConnectionState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val connectionType: ConnectionType = ConnectionType.NONE,
    val latencyMs: Int = 0,
    val lastPingTime: Long = 0,
    val errorMessage: String? = null
) {
    enum class ConnectionType {
        USB, WIFI_DIRECT, NONE
    }
}

data class SafetyState(
    val isEmergencyStopActive: Boolean = false,
    val isWatchdogTriggered: Boolean = false,
    val lastHeartbeatReceived: Long = 0,
    val watchdogTimeoutMs: Long = 2000,
    val packetErrors: Int = 0,
    val isArmLocked: Boolean = false,
    val isVehicleLocked: Boolean = false
) {
    val isSystemSafe: Boolean
        get() = !isEmergencyStopActive && !isWatchdogTriggered
}

data class VideoStreamState(
    val isStreaming: Boolean = false,
    val fps: Int = 0,
    val bitrate: Int = 0,
    val resolution: String = "0x0",
    val isFullscreen: Boolean = false,
    val error: String? = null,
    val reconnectAttempts: Int = 0
)

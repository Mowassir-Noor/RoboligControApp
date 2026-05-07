package com.robolig.control.presentation.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.robolig.control.data.repository.ArmPreset
import com.robolig.control.data.repository.RobotRepository
import com.robolig.control.domain.model.ArmState
import com.robolig.control.domain.model.ConnectionState
import com.robolig.control.domain.model.PTZState
import com.robolig.control.domain.model.SafetyState
import com.robolig.control.domain.model.TelemetryData
import com.robolig.control.domain.model.VehicleState
import com.robolig.control.domain.model.VideoStreamState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class MainUiState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val connectionType: ConnectionState.ConnectionType = ConnectionState.ConnectionType.NONE,
    val connectionError: String? = null,

    val vehicleState: VehicleState = VehicleState(),
    val armState: ArmState = ArmState(),
    val ptzState: PTZState = PTZState(),

    val telemetryData: TelemetryData? = null,
    val safetyState: SafetyState = SafetyState(),

    val videoBitmap: Bitmap? = null,
    val videoFps: Int = 0,
    val videoBitrate: Int = 0,
    val isVideoStreaming: Boolean = false,
    val videoError: String? = null,

    val currentPage: ControlPage = ControlPage.VEHICLE,
    val isEmergencyActive: Boolean = false,
    val isFullscreenVideo: Boolean = false
) {
    enum class ControlPage {
        VEHICLE, ARM
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val robotRepository: RobotRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // Collect all repository flows and combine into UI state
        combine(
            robotRepository.connectionState,
            robotRepository.vehicleState,
            robotRepository.armState,
            robotRepository.ptzState,
            robotRepository.telemetryData,
            robotRepository.safetyState,
            robotRepository.videoStreamState,
            robotRepository.getVideoFrame()
        ) { values ->
            val connection = values[0] as ConnectionState
            val vehicle = values[1] as VehicleState
            val arm = values[2] as ArmState
            val ptz = values[3] as PTZState
            val telemetry = values[4] as TelemetryData?
            val safety = values[5] as SafetyState
            val videoState = values[6] as VideoStreamState
            val videoBitmap = values[7] as Bitmap?

            _uiState.update { current ->
                current.copy(
                    isConnected = connection.isConnected,
                    isConnecting = connection.isConnecting,
                    connectionType = connection.connectionType,
                    connectionError = connection.errorMessage,
                    vehicleState = vehicle,
                    armState = arm,
                    ptzState = ptz,
                    telemetryData = telemetry,
                    safetyState = safety,
                    videoBitmap = videoBitmap,
                    videoFps = videoState.fps,
                    videoBitrate = videoState.bitrate,
                    isVideoStreaming = videoState.isStreaming,
                    videoError = videoState.error,
                    isEmergencyActive = safety.isEmergencyStopActive
                )
            }
        }.launchIn(viewModelScope)
    }

    // Vehicle Control
    fun updateVehicleControl(throttle: Float, steering: Float) {
        robotRepository.updateVehicleControl(throttle, steering)
    }

    fun setVehicleBoost(active: Boolean) {
        robotRepository.setVehicleBoost(active)
    }

    fun setVehicleBrake(active: Boolean) {
        robotRepository.setVehicleBrake(active)
    }

    // Arm Control
    fun updateArmControl(
        baseRotation: Float? = null,
        shoulder: Float? = null,
        elbow: Float? = null,
        wristPitch: Float? = null,
        wristRoll: Float? = null,
        gripper: Float? = null
    ) {
        robotRepository.updateArmControl(
            baseRotation = baseRotation,
            shoulder = shoulder,
            elbow = elbow,
            wristPitch = wristPitch,
            wristRoll = wristRoll,
            gripper = gripper
        )
    }

    fun setArmPrecisionMode(enabled: Boolean) {
        robotRepository.setArmPrecisionMode(enabled)
    }

    fun setArmLock(locked: Boolean) {
        robotRepository.setArmLock(locked)
    }

    fun applyArmPreset(preset: ArmPreset) {
        robotRepository.applyArmPreset(preset)
    }

    // PTZ Control
    fun updatePTZControl(pan: Float, tilt: Float, zoom: Float = 0f) {
        robotRepository.updatePTZControl(pan, tilt, zoom)
    }

    fun centerPTZ() {
        robotRepository.centerPTZ()
    }

    // Safety
    fun triggerEmergencyStop() {
        robotRepository.triggerEmergencyStop()
    }

    fun resetEmergencyStop() {
        robotRepository.resetEmergencyStop()
    }

    // Navigation
    fun setCurrentPage(page: MainUiState.ControlPage) {
        _uiState.update { it.copy(currentPage = page) }
    }

    fun toggleFullscreenVideo() {
        _uiState.update { it.copy(isFullscreenVideo = !it.isFullscreenVideo) }
    }

    override fun onCleared() {
        super.onCleared()
        robotRepository.cleanup()
    }
}

package com.robolig.control

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RoboligApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Control Service Channel
            val controlChannel = NotificationChannel(
                CHANNEL_CONTROL,
                "Robot Control",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active robot control session"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
            }

            // Video Stream Channel
            val videoChannel = NotificationChannel(
                CHANNEL_VIDEO,
                "Video Stream",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live video stream from robot"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
            }

            notificationManager.createNotificationChannels(listOf(controlChannel, videoChannel))
        }
    }

    companion object {
        const val CHANNEL_CONTROL = "robolig_control"
        const val CHANNEL_VIDEO = "robolig_video"
    }
}

package com.robolig.control.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.robolig.control.RoboligApplication
import com.robolig.control.video.VideoStreamManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class VideoStreamService : Service() {

    @Inject
    lateinit var videoManager: VideoStreamManager

    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, createNotification())
        videoManager.startStream()
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, createNotification())
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        videoManager.stopStream()
    }

    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, RoboligApplication.CHANNEL_VIDEO)
            .setContentTitle("VIDEO STREAM ACTIVE")
            .setContentText("Live feed from robot camera")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    inner class LocalBinder : Binder() {
        fun getService(): VideoStreamService = this@VideoStreamService
        fun getVideoManager(): VideoStreamManager = videoManager
    }

    companion object {
        private const val NOTIFICATION_ID = 1002
    }
}

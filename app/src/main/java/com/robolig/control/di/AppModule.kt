package com.robolig.control.di

import android.content.Context
import com.robolig.control.data.repository.RobotRepository
import com.robolig.control.usb.UsbSerialManager
import com.robolig.control.video.VideoStreamManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideUsbSerialManager(@ApplicationContext context: Context): UsbSerialManager {
        return UsbSerialManager(context).apply { initialize() }
    }

    @Provides
    @Singleton
    fun provideVideoStreamManager(): VideoStreamManager {
        return VideoStreamManager()
    }

    @Provides
    @Singleton
    fun provideRobotRepository(
        usbManager: UsbSerialManager,
        videoManager: VideoStreamManager
    ): RobotRepository {
        return RobotRepository(usbManager, videoManager)
    }
}

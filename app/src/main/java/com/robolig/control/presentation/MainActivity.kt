package com.robolig.control.presentation

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.robolig.control.data.repository.RobotRepository
import com.robolig.control.presentation.screens.MainControlScreen
import com.robolig.control.presentation.theme.RoboligTheme
import com.robolig.control.presentation.viewmodel.MainViewModel
import com.robolig.control.service.RobotControlService
import com.robolig.control.service.VideoStreamService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var robotService: RobotControlService? = null
    private var videoService: VideoStreamService? = null
    private var robotRepository: RobotRepository? = null

    private val robotServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as RobotControlService.LocalBinder
            robotService = binder.getService()
            robotRepository = binder.getRepository()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            robotService = null
            robotRepository = null
        }
    }

    private val videoServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as VideoStreamService.LocalBinder
            videoService = binder.getService()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            videoService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Start and bind services
        startServices()

        setContent {
            RoboligTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RoboligApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
    }

    override fun onDestroy() {
        super.onDestroy()
        unbindService(robotServiceConnection)
        unbindService(videoServiceConnection)
    }

    private fun startServices() {
        // Start Robot Control Service
        Intent(this, RobotControlService::class.java).also { intent ->
            startForegroundService(intent)
            bindService(intent, robotServiceConnection, Context.BIND_AUTO_CREATE)
        }

        // Start Video Stream Service
        Intent(this, VideoStreamService::class.java).also { intent ->
            startForegroundService(intent)
            bindService(intent, videoServiceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
    }
}

@Composable
fun RoboligApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        // Initial setup if needed
    }

    MainControlScreen(
        viewModel = viewModel,
        uiState = uiState
    )
}

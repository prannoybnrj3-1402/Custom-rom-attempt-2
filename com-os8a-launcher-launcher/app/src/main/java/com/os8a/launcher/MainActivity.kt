package com.os8a.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.os8a.launcher.data.AppRepository
import com.os8a.launcher.data.DeviceControls
import com.os8a.launcher.data.PinnedStore
import com.os8a.launcher.data.ShellPrefs
import com.os8a.launcher.data.SystemMonitor
import com.os8a.launcher.ui.LauncherScreen

class MainActivity : ComponentActivity() {
    private lateinit var controller: LauncherController
    private var receiversRegistered = false

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            controller.refreshHud()
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            controller.refreshApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()

        val pinnedStore = PinnedStore(applicationContext)
        val shellPrefs = ShellPrefs(applicationContext)
        val appRepository = AppRepository(applicationContext, pinnedStore)
        val systemMonitor = SystemMonitor(applicationContext)
        val deviceControls = DeviceControls(applicationContext)
        controller = LauncherController(
            appContext = applicationContext,
            appRepository = appRepository,
            pinnedStore = pinnedStore,
            systemMonitor = systemMonitor,
            shellPrefs = shellPrefs,
            deviceControls = deviceControls
        )
        controller.refreshApps()
        controller.refreshHud()
        controller.refreshControls()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                controller.handleBackPressed()
            }
        })

        setContent {
            LauncherScreen(controller = controller)
        }
    }

    override fun onStart() {
        super.onStart()
        controller.refreshApps()
        controller.refreshHud()
        controller.refreshControls()
        if (!receiversRegistered) {
            val sysFilter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            ContextCompat.registerReceiver(
                this,
                systemReceiver,
                sysFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )

            val pkgFilter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                this,
                packageReceiver,
                pkgFilter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiversRegistered = true
        }
    }

    override fun onResume() {
        super.onResume()
        controller.refreshControls()
    }

    override fun onStop() {
        if (receiversRegistered) {
            runCatching { unregisterReceiver(systemReceiver) }
            runCatching { unregisterReceiver(packageReceiver) }
            receiversRegistered = false
        }
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    private fun enableImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controllerCompat = WindowInsetsControllerCompat(window, window.decorView)
        controllerCompat.hide(WindowInsetsCompat.Type.statusBars())
        controllerCompat.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

package com.periodtrader.app

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.periodtrader.app.notifications.PeriodTraderNotificationHelper

/** Single-activity dark Edge-to-Edge entry point for PeriodTrader (時限トレード). */
class MainActivity : ComponentActivity() {
    private var launchSlotIndex by mutableIntStateOf(-1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchSlotIndex = extractLaunchSlot(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val app = application as PeriodTraderApplication
        setContent {
            PeriodTraderNavigation(
                app = app,
                launchSlotIndex = launchSlotIndex,
                onConsumeLaunchSlot = { launchSlotIndex = -1 }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val idx = extractLaunchSlot(intent)
        if (idx >= 0) launchSlotIndex = idx
    }

    private fun extractLaunchSlot(src: Intent?): Int =
        src?.getIntExtra(PeriodTraderNotificationHelper.EXTRA_OPEN_SLOT_INDEX, -1) ?: -1
}

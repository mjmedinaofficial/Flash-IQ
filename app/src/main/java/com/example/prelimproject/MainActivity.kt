package com.example.prelimproject

import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.prelimproject.navigation.AppNavigation
import com.example.prelimproject.ui.theme.FlashIQTheme
import com.example.prelimproject.ui.theme.Ios

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighestRefreshRate()

        setContent {
            FlashIQTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Ios.colors.groupedBackground)
                ) {
                    AppNavigation()
                }
            }
        }
    }

    /**
     * Many phones default apps to 60 Hz unless the window asks for more.
     * Pick the fastest mode at the current resolution so animations run at 90/120 Hz.
     */
    private fun requestHighestRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val display: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display ?: return
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        val current = display.mode
        val best = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
    }
}

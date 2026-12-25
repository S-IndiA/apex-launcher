package com.apex.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.apex.launcher.ui.ApexLauncherRoot
import com.apex.launcher.ui.theme.ApexTheme

class MainActivity : ComponentActivity() {

    private var openSettingsRequestCount by mutableIntStateOf(0)
    private var openSettingsInitially by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        openSettingsInitially = intent?.action == Intent.ACTION_APPLICATION_PREFERENCES

        setContent {
            ApexTheme {
                ApexLauncherRoot(
                    openSettingsInitially = openSettingsInitially,
                    openSettingsRequestCount = openSettingsRequestCount,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_APPLICATION_PREFERENCES) {
            openSettingsRequestCount += 1
        }
    }
}

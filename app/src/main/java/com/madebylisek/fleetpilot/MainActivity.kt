package com.madebylisek.fleetpilot

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.madebylisek.fleetpilot.core.navigation.AppNavigation
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.feature.auth.SessionState
import com.madebylisek.fleetpilot.feature.auth.SessionViewModel

class MainActivity : ComponentActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val session = sessionViewModel
        val splashDeadline = SystemClock.elapsedRealtime() + 350
        splash.setKeepOnScreenCondition {
            session.state.value == SessionState.Checking && SystemClock.elapsedRealtime() < splashDeadline
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            FleetPilotTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = FleetPilotTheme.colors.surface
                ) {
                    AppNavigation(session)
                }
            }
        }
    }
}

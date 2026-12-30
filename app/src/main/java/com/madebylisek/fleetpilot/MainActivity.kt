package com.madebylisek.fleetpilot

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.feature.auth.LoginRoute

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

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
                    LoginRoute(
                        onLoginSuccess = {},
                        onForgotPasswordClick = {},
                        onCreateAccountClick = {},
                        onInvitationClick = {}
                    )
                }
            }
        }
    }
}
package com.madebylisek.fleetpilot

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.feature.auth.LoginRoute
import com.madebylisek.fleetpilot.feature.splash.SplashAnimScreen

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
                var splashCompleted by remember {
                    mutableStateOf(false)
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = FleetPilotTheme.colors.surface
                ) {
                    if (!splashCompleted) {
                        SplashAnimScreen(
                            onAnimationComplete = {
                                splashCompleted = true
                            }
                        )
                    } else {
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
}
package com.madebylisek.fleetpilot.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.madebylisek.fleetpilot.feature.auth.LoginRoute
import com.madebylisek.fleetpilot.feature.auth.OwnerRegistrationRoute
import com.madebylisek.fleetpilot.feature.auth.PasswordResetRoute

private object Routes {
    const val LOGIN = "login"
    const val PASSWORD_RESET = "password_reset"
    const val OWNER_REGISTRATION = "owner_registration"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) {
            LoginRoute(
                onLoginSuccess = {},
                onForgotPasswordClick = {
                    navController.navigate(Routes.PASSWORD_RESET) {
                        launchSingleTop = true
                    }
                },
                onCreateAccountClick = {
                    navController.navigate(Routes.OWNER_REGISTRATION) {
                        launchSingleTop = true
                    }
                },
                onInvitationClick = {}
            )
        }

        composable(Routes.PASSWORD_RESET) {
            PasswordResetRoute(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.OWNER_REGISTRATION) {
            OwnerRegistrationRoute(onBackClick = { navController.popBackStack() })
        }
    }
}

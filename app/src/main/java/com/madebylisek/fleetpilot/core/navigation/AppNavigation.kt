package com.madebylisek.fleetpilot.core.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.madebylisek.fleetpilot.feature.auth.DriverOnboardingRoute
import com.madebylisek.fleetpilot.feature.auth.DriverOnboardingViewModel
import com.madebylisek.fleetpilot.feature.auth.EmailVerificationRoute
import com.madebylisek.fleetpilot.feature.auth.EmailVerificationViewModel
import com.madebylisek.fleetpilot.feature.auth.LoginRoute
import com.madebylisek.fleetpilot.feature.auth.LoginViewModel
import com.madebylisek.fleetpilot.feature.auth.OrganizationCreationRoute
import com.madebylisek.fleetpilot.feature.auth.OwnerRegistrationRoute
import com.madebylisek.fleetpilot.feature.auth.PasswordResetRoute

private object Routes {
    const val LOGIN = "login"
    const val PASSWORD_RESET = "password_reset"
    const val OWNER_REGISTRATION = "owner_registration"
    const val EMAIL_VERIFICATION = "email_verification"
    const val ORGANIZATION_CREATION = "organization_creation"
    const val DRIVER_ONBOARDING = "driver_onboarding"
}

private const val UID = "uid"
private const val SEND_AUTOMATICALLY = "sendAutomatically"
private const val DRIVER = "driver"
private const val AUTO_SEND_CONSUMED = "autoSendConsumed"

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) { entry ->
            val driverViewModel: DriverOnboardingViewModel = viewModel(viewModelStoreOwner = entry)
            val openDriver: () -> Unit = {
                if (navController.currentBackStackEntry == entry) {
                    navController.navigate(Routes.DRIVER_ONBOARDING) { launchSingleTop = true }
                }
            }
            LoginRoute(
                onLoginSuccess = {
                    if (navController.currentBackStackEntry == entry &&
                        driverViewModel.consumeResumeAfterLogin()
                    ) openDriver()
                },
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
                onInvitationClick = openDriver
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
            OwnerRegistrationRoute(
                onBackClick = { navController.popBackStack() },
                onRegistrationComplete = { verification ->
                    if (navController.currentDestination?.route == Routes.OWNER_REGISTRATION) {
                        val uid = Uri.encode(verification.uid)
                        navController.navigate(
                            "${Routes.EMAIL_VERIFICATION}/$uid?sendAutomatically=${verification.sendAutomatically}"
                        ) {
                            popUpTo(Routes.OWNER_REGISTRATION) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.DRIVER_ONBOARDING) { entry ->
            val loginEntry = remember(entry) { navController.getBackStackEntry(Routes.LOGIN) }
            val driverViewModel: DriverOnboardingViewModel = viewModel(viewModelStoreOwner = loginEntry)
            val verificationViewModel: EmailVerificationViewModel = viewModel(viewModelStoreOwner = loginEntry)
            DriverOnboardingRoute(
                viewModel = driverViewModel,
                onVerifyEmail = { verification ->
                    if (navController.currentBackStackEntry == entry) {
                        val uid = Uri.encode(verification.uid)
                        navController.navigate(
                            "${Routes.EMAIL_VERIFICATION}/$uid?$SEND_AUTOMATICALLY=${verification.sendAutomatically}&$DRIVER=true"
                        ) { launchSingleTop = true }
                    }
                },
                onLogin = { resume, signOut ->
                    if (navController.currentBackStackEntry == entry) {
                        val signedOut = signOut && verificationViewModel.signOut()
                        driverViewModel.prepareLogin(resume, signOut && !signedOut)
                        ViewModelProvider(loginEntry)[LoginViewModel::class.java].resetAfterSignOut()
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = "${Routes.EMAIL_VERIFICATION}/{$UID}?$SEND_AUTOMATICALLY={$SEND_AUTOMATICALLY}&$DRIVER={$DRIVER}",
            arguments = listOf(
                navArgument(UID) { type = NavType.StringType },
                navArgument(SEND_AUTOMATICALLY) {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument(DRIVER) {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { entry ->
            val loginEntry = remember(entry) { navController.getBackStackEntry(Routes.LOGIN) }
            val verificationViewModel: EmailVerificationViewModel = viewModel(viewModelStoreOwner = loginEntry)
            val uid = requireNotNull(entry.arguments?.getString(UID))
            val driverViewModel = if (entry.arguments?.getBoolean(DRIVER) == true) {
                viewModel<DriverOnboardingViewModel>(viewModelStoreOwner = loginEntry)
            } else {
                null
            }
            EmailVerificationRoute(
                uid = uid,
                continueLabel = if (driverViewModel == null) "Przejdź do organizacji"
                else "Przejdź do akceptacji",
                takeAutomaticSend = {
                    val shouldSend = entry.arguments?.getBoolean(SEND_AUTOMATICALLY) == true &&
                        entry.savedStateHandle.get<Boolean>(AUTO_SEND_CONSUMED) != true
                    if (shouldSend) entry.savedStateHandle[AUTO_SEND_CONSUMED] = true
                    shouldSend
                },
                onSignedOut = {
                    ViewModelProvider(loginEntry)[LoginViewModel::class.java].resetAfterSignOut()
                    if (driverViewModel == null) {
                        navController.popBackStack()
                    } else {
                        driverViewModel.prepareLogin(resume = true, signOut = false)
                        navController.popBackStack(Routes.LOGIN, inclusive = false)
                    }
                },
                onContinue = {
                    if (navController.currentBackStackEntry == entry) {
                        if (driverViewModel == null) {
                            navController.navigate("${Routes.ORGANIZATION_CREATION}/${Uri.encode(uid)}") {
                                launchSingleTop = true
                            }
                        } else if (driverViewModel.openAcceptance(uid)) {
                            navController.popBackStack()
                        }
                    }
                },
                viewModel = verificationViewModel
            )
        }

        composable(
            route = "${Routes.ORGANIZATION_CREATION}/{$UID}",
            arguments = listOf(navArgument(UID) { type = NavType.StringType })
        ) { entry ->
            OrganizationCreationRoute(
                uid = requireNotNull(entry.arguments?.getString(UID)),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

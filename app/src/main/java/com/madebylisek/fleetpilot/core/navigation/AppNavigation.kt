package com.madebylisek.fleetpilot.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.madebylisek.fleetpilot.data.model.UserRole
import com.madebylisek.fleetpilot.feature.auth.DriverOnboardingRoute
import com.madebylisek.fleetpilot.feature.auth.DriverOnboardingViewModel
import com.madebylisek.fleetpilot.feature.auth.EmailVerificationRoute
import com.madebylisek.fleetpilot.feature.auth.EmailVerificationViewModel
import com.madebylisek.fleetpilot.feature.auth.LoginRoute
import com.madebylisek.fleetpilot.feature.auth.OrganizationCreationRoute
import com.madebylisek.fleetpilot.feature.auth.OwnerRegistrationRoute
import com.madebylisek.fleetpilot.feature.auth.PasswordResetRoute
import com.madebylisek.fleetpilot.feature.auth.ResumeProfileScreen
import com.madebylisek.fleetpilot.feature.auth.SessionState
import com.madebylisek.fleetpilot.feature.auth.SessionStatusScreen
import com.madebylisek.fleetpilot.feature.auth.SessionViewModel
import com.madebylisek.fleetpilot.feature.driver.workspace.DriverWorkspaceScreen
import com.madebylisek.fleetpilot.feature.shared.settings.SettingsViewModel

private const val APP_GRAPH = "fleetpilot"

private object Routes {
    const val STARTUP = "startup"
    const val LOGIN = "login"
    const val PASSWORD_RESET = "password_reset"
    const val RESUME_PROFILE = "resume_profile"
    const val OWNER_REGISTRATION = "owner_registration"
    const val DRIVER_ONBOARDING = "driver_onboarding"
    const val EMAIL_VERIFICATION = "email_verification"
    const val ORGANIZATION_CREATION = "organization_creation"
    const val OWNER_DASHBOARD = "owner_dashboard"
    const val DRIVER_WORKSPACE = "driver_workspace"
}

@Composable
fun AppNavigation(
    sessionViewModel: SessionViewModel,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val destination by sessionViewModel.state.collectAsStateWithLifecycle()
    val session = destination
    val driverViewModel: DriverOnboardingViewModel = viewModel()
    val verificationViewModel: EmailVerificationViewModel = viewModel()
    var loginIntroConsumed by rememberSaveable { mutableStateOf(false) }
    val currentSession by rememberUpdatedState(session)

    val signOut: () -> Unit = {
        verificationViewModel.resetSession()
        driverViewModel.clearInvitation()
        sessionViewModel.signOut()
    }

    if (session is SessionState.Checking || session is SessionState.Error) {
        SessionStatusScreen(
            error = (session as? SessionState.Error)?.message,
            onRetry = { sessionViewModel.resolve() },
            onSignOut = signOut
        )
        return
    }

    fun openRegistration(route: String) {
        sessionViewModel.beginOnboarding()
        navController.navigate(route) { launchSingleTop = true }
    }

    NavHost(navController = navController, startDestination = Routes.STARTUP, route = APP_GRAPH) {
        composable(Routes.STARTUP) {}

        composable(Routes.LOGIN) {
            if (currentSession is SessionState.SignedOut) {
                val skipIntro = remember { loginIntroConsumed }
                LaunchedEffect(Unit) { loginIntroConsumed = true }
                LoginRoute(
                    onLoginSuccess = sessionViewModel::onLoginSucceeded,
                    onForgotPasswordClick = {
                        navController.navigate(Routes.PASSWORD_RESET) { launchSingleTop = true }
                    },
                    onCreateAccountClick = { openRegistration(Routes.OWNER_REGISTRATION) },
                    onInvitationClick = { openRegistration(Routes.DRIVER_ONBOARDING) },
                    skipStartupIntro = skipIntro
                )
            }
        }

        composable(Routes.PASSWORD_RESET) {
            if (currentSession is SessionState.SignedOut) {
                PasswordResetRoute(onBackClick = { navController.popBackStack() })
            }
        }

        composable(Routes.RESUME_PROFILE) {
            if (currentSession is SessionState.ResumeProfile) {
                ResumeProfileScreen(
                    onOwner = { openRegistration(Routes.OWNER_REGISTRATION) },
                    onDriver = { openRegistration(Routes.DRIVER_ONBOARDING) },
                    onSignOut = signOut
                )
            }
        }

        composable(Routes.OWNER_REGISTRATION) { entry ->
            if (currentSession.canOpenRegistration()) {
                OwnerRegistrationRoute(
                    onBackClick = { sessionViewModel.resolve() },
                    onRegistrationComplete = { verification ->
                        if (navController.currentBackStackEntry == entry) {
                            sessionViewModel.resolve(verification.uid.takeIf { verification.sendAutomatically })
                        }
                    }
                )
            }
        }

        composable(Routes.DRIVER_ONBOARDING) { entry ->
            if (currentSession.canOpenRegistration()) {
                DriverOnboardingRoute(
                    viewModel = driverViewModel,
                    onVerifyEmail = { verification ->
                        if (navController.currentBackStackEntry == entry) {
                            sessionViewModel.resolve(verification.uid.takeIf { verification.sendAutomatically })
                        }
                    },
                    onLogin = { resume, signOutRequested ->
                        if (navController.currentBackStackEntry == entry) {
                            driverViewModel.prepareLogin(resume, signOut = false)
                            if (signOutRequested) {
                                verificationViewModel.resetSession()
                                sessionViewModel.signOut()
                            } else {
                                sessionViewModel.resolve()
                            }
                        }
                    },
                    onComplete = {
                        if (navController.currentBackStackEntry == entry) sessionViewModel.resolve()
                    }
                )
            }
        }

        composable(Routes.EMAIL_VERIFICATION) { entry ->
            val verification = currentSession as? SessionState.VerifyEmail
            if (verification != null) {
                EmailVerificationRoute(
                    uid = verification.uid,
                    continueLabel = "Kontynuuj",
                    takeAutomaticSend = { sessionViewModel.takeAutomaticVerification(verification.uid) },
                    onSignedOut = { sessionViewModel.resolve() },
                    onContinue = {
                        if (navController.currentBackStackEntry == entry) sessionViewModel.resolve()
                    },
                    viewModel = verificationViewModel
                )
            }
        }

        composable(Routes.ORGANIZATION_CREATION) { entry ->
            val creation = currentSession as? SessionState.CreateOrganization
            if (creation != null) {
                OrganizationCreationRoute(
                    uid = creation.uid,
                    onBackClick = signOut,
                    onCreated = {
                        if (navController.currentBackStackEntry == entry) sessionViewModel.resolve()
                    }
                )
            }
        }

        composable(Routes.OWNER_DASHBOARD) {
            val workspace = currentSession as? SessionState.Workspace
            if (workspace?.role == UserRole.OWNER) {
                OwnerNavigation(
                    uid = workspace.uid,
                    organizationId = workspace.organization.id,
                    organizationName = workspace.organization.name,
                    onSignOut = signOut,
                    settingsViewModel = settingsViewModel
                )
            }
        }

        composable(Routes.DRIVER_WORKSPACE) {
            val workspace = currentSession as? SessionState.Workspace
            if (workspace?.role == UserRole.DRIVER) {
                DriverWorkspaceScreen(workspace.organization.name, signOut)
            }
        }
    }

    LaunchedEffect(session) {
        if (!sessionViewModel.consumeNavigation(session)) return@LaunchedEffect
        if (session !is SessionState.VerifyEmail) verificationViewModel.resetSession()
        val route = when (session) {
            is SessionState.SignedOut -> Routes.LOGIN
            is SessionState.VerifyEmail -> Routes.EMAIL_VERIFICATION
            is SessionState.ResumeProfile -> {
                val resumeFromLogin = driverViewModel.consumeResumeAfterLogin()
                if (driverViewModel.resumeAcceptance(session.uid) || resumeFromLogin) {
                    Routes.DRIVER_ONBOARDING
                } else {
                    Routes.RESUME_PROFILE
                }
            }
            is SessionState.CreateOrganization -> Routes.ORGANIZATION_CREATION
            is SessionState.Workspace -> when (session.role) {
                UserRole.OWNER -> Routes.OWNER_DASHBOARD
                UserRole.DRIVER -> {
                    driverViewModel.clearInvitation()
                    Routes.DRIVER_WORKSPACE
                }
            }
            SessionState.Checking, is SessionState.Error -> return@LaunchedEffect
        }
        if (session !is SessionState.SignedOut) loginIntroConsumed = true
        navController.replaceRoot(route)
    }
}

private fun SessionState.canOpenRegistration(): Boolean =
    this is SessionState.SignedOut || this is SessionState.ResumeProfile

private fun NavHostController.replaceRoot(route: String) {
    navigate(route) {
        popUpTo(APP_GRAPH)
        launchSingleTop = true
    }
}

package com.madebylisek.fleetpilot.feature.auth

import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun DriverOnboardingRoute(
    viewModel: DriverOnboardingViewModel,
    onVerifyEmail: (DriverVerificationRequest) -> Unit,
    onLogin: (resume: Boolean, signOut: Boolean) -> Unit,
    onComplete: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.refreshSession()
    }
    LaunchedEffect(state.verification) {
        state.verification?.let {
            onVerifyEmail(it)
            viewModel.consumeVerificationRequest()
        }
    }
    LaunchedEffect(state.step) {
        if (state.step == DriverOnboardingStep.COMPLETE) onComplete()
    }

    val goBack: () -> Unit = {
        if (!state.isLoading) {
            when (state.step) {
                DriverOnboardingStep.INVITATION -> onLogin(false, false)
                DriverOnboardingStep.REGISTRATION -> viewModel.clearInvitation()
                DriverOnboardingStep.ACCEPTANCE -> viewModel.returnToRegistration()
                DriverOnboardingStep.COMPLETE -> {
                    viewModel.clearInvitation()
                    onLogin(false, true)
                }
            }
        }
    }
    BackHandler(onBack = goBack)

    DriverOnboardingScreen(
        state = state,
        onBack = goBack,
        onCodeChange = viewModel::onCodeChange,
        onPaste = {
            val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
            val text = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text else null
            viewModel.pasteCode(text?.toString())
        },
        onCheckInvitation = viewModel::checkInvitation,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTermsChange = viewModel::onTermsChange,
        onVerifyEmail = viewModel::continueToVerification,
        onAcceptInvitation = viewModel::acceptInvitation,
        onUseExistingAccount = { onLogin(true, state.accountEmail != null) }
    )
}

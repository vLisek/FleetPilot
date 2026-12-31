package com.madebylisek.fleetpilot.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EmailVerificationRoute(
    uid: String,
    continueLabel: String,
    takeAutomaticSend: () -> Boolean,
    onSignedOut: () -> Unit,
    onContinue: () -> Unit,
    viewModel: EmailVerificationViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uid, viewModel) {
        viewModel.start(uid, sendAutomatically = takeAutomaticSend())
    }

    val returnToLogin: () -> Unit = {
        if (viewModel.signOut()) onSignedOut()
    }
    BackHandler(onBack = returnToLogin)

    EmailVerificationScreen(
        state = state,
        onCheck = viewModel::checkVerification,
        onResend = viewModel::resend,
        continueLabel = continueLabel,
        onContinue = onContinue,
        onBackClick = returnToLogin
    )
}

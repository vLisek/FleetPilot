package com.madebylisek.fleetpilot.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.EmailAuthProvider

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    fun observeSessionUid() = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun createAccount(email: String, password: String): FirebaseUser {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        return requireNotNull(result.user)
    }

    suspend fun signIn(
        email: String,
        password: String
    ): FirebaseUser {
        val result = auth.signInWithEmailAndPassword(
            email,
            password
        ).await()

        return requireNotNull(result.user)
    }

    suspend fun sendPasswordResetEmail(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    suspend fun reloadUser(uid: String): FirebaseUser? {
        val user = currentUser?.takeIf { it.uid == uid } ?: return null
        user.reload().await()
        return currentUser?.takeIf { it.uid == uid }
    }

    suspend fun sendEmailVerification(user: FirebaseUser) {
        user.sendEmailVerification().await()
    }

    suspend fun refreshIdToken(user: FirebaseUser) {
        user.getIdToken(true).await()
    }

    suspend fun changePassword(
        uid: String,
        currentPassword: String,
        newPassword: String
    ) {
        val user = currentUser
            ?.takeIf { it.uid == uid }
            ?: error("Brak aktywnej sesji.")

        val email = requireNotNull(user.email)

        val credential = EmailAuthProvider.getCredential(
            email,
            currentPassword
        )

        user.reauthenticate(credential).await()

        check(currentUser?.uid == uid)

        user.updatePassword(newPassword).await()
    }

    fun signOut() {
        auth.signOut()
    }
}

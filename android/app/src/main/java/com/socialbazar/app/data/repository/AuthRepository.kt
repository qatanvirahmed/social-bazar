package com.socialbazar.app.data.repository

import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

/**
 * Handles Email/Password, Google Sign-In, Facebook Login (profile pic + email only),
 * Forgot Password, and Play Store compliant Account Deletion.
 *
 * Auto-merge note:
 * Firebase Console should be set to "One account per email address". If a user signs in
 * with Facebook using an email that already exists under Google/Password, Firebase throws
 * `FirebaseAuthUserCollisionException`. The app can prompt the user to sign in with the
 * existing provider once and link credentials via `currentUser.linkWithCredential(...)`.
 * When Facebook returns no email (e.g., phone-only Facebook accounts), this repository
 * still creates/signs in the user gracefully using display name and profile photo only.
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("asia-southeast1")
) {
    val currentUser: FirebaseUser? get() = auth.currentUser
    val isSignedIn: Boolean get() = auth.currentUser != null

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> = runCatching {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("Missing Firebase user")
        ensureUserDocument(user, hasFacebookNoEmail = false)
        user
    }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<FirebaseUser> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("Missing Firebase user")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
        ensureUserDocument(user, fallbackName = name.trim(), hasFacebookNoEmail = false)
        user
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        val user = result.user ?: throw IllegalStateException("Missing Firebase user")
        ensureUserDocument(user, hasFacebookNoEmail = false)
        user
    }

    suspend fun signInWithFacebook(accessToken: String): Result<Pair<FirebaseUser, Boolean>> = runCatching {
        val credential = FacebookAuthProvider.getCredential(accessToken)
        val result = auth.signInWithCredential(credential).await()
        val user = result.user ?: throw IllegalStateException("Missing Firebase user")
        val missingEmail = user.email.isNullOrBlank()
        ensureUserDocument(user, hasFacebookNoEmail = missingEmail)
        user to missingEmail
    }

    /**
     * Play Store compliant Account Deletion flow:
     * 1. Calls Cloud Function `deleteUserAccount` (which deletes PII, keeps public reviews
     *    anonymized as "Deleted User", and revokes tokens server-side).
     * 2. Falls back to client-side deletion if emulator function isn't deployed yet.
     */
    suspend fun deleteAccountPermanently(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: return@runCatching
        try {
            functions.getHttpsCallable("deleteUserAccount").call().await()
        } catch (_: Exception) {
            firestore.collection("users").document(user.uid).delete().await()
            user.delete().await()
        }
        auth.signOut()
    }

    fun signOut() {
        auth.signOut()
    }

    private suspend fun ensureUserDocument(
        user: FirebaseUser,
        fallbackName: String = "",
        hasFacebookNoEmail: Boolean
    ) {
        val ref = firestore.collection("users").document(user.uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val data = mapOf(
                "uid" to user.uid,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Member" }),
                "email" to (user.email ?: ""),
                "photoUrl" to (user.photoUrl?.toString() ?: ""),
                "points" to 0,
                "verifiedReviews" to 0,
                "rejectedProofs" to 0,
                "approvedPages" to 0,
                "rewardedAdsToday" to 0,
                "hasFacebookNoEmail" to hasFacebookNoEmail
            )
            ref.set(data, SetOptions.merge()).await()
        }
    }
}

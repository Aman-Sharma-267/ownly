package com.ownly.app.data.repo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** The email has an account, but the password did not match it. */
class WrongPasswordException : Exception("Wrong password for this email.")

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    fun currentUser(): FirebaseUser? = auth.currentUser

    /** Cold flow of the signed-in user; emits null when signed out. */
    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * One-step email sign-in: signs the user in, and creates the account the
     * first time that email is used, so there is no sign-up mode to pick.
     */
    suspend fun signInOrCreate(email: String, password: String): Result<FirebaseUser> = runCatching {
        val clean = email.trim()
        val existing = runCatching { auth.signInWithEmailAndPassword(clean, password).await().user }
        existing.getOrNull()?.let { return@runCatching it }

        try {
            createAccount(clean, password)
        } catch (_: FirebaseAuthUserCollisionException) {
            // The account exists, so only the password can have been wrong.
            throw WrongPasswordException()
        }
    }

    /** Signs in with the ID token returned by the Google account picker. */
    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val user = auth.signInWithCredential(credential).await().user
            ?: error("Google sign-in failed")
        saveProfile(user)
        user
    }

    fun signOut() {
        auth.signOut()
    }

    private suspend fun createAccount(email: String, password: String): FirebaseUser {
        val user = auth.createUserWithEmailAndPassword(email, password).await().user
            ?: error("Account could not be created")
        val name = email.substringBefore('@')
        runCatching { user.updateProfile(userProfileChangeRequest { displayName = name }).await() }
        db.collection("users").document(user.uid).set(
            mapOf(
                "name" to name,
                "email" to email,
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
        return user
    }

    /** Keeps the user document in sync without resetting its creation date. */
    private suspend fun saveProfile(user: FirebaseUser) {
        val doc = db.collection("users").document(user.uid)
        val profile = mapOf(
            "name" to (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@').orEmpty()),
            "email" to user.email.orEmpty(),
        )
        if (doc.get().await().exists()) {
            doc.set(profile, SetOptions.merge()).await()
        } else {
            doc.set(profile + ("createdAt" to System.currentTimeMillis())).await()
        }
    }
}

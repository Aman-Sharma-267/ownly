package com.ownly.app.data.repo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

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

    suspend fun signUp(name: String, email: String, password: String): Result<FirebaseUser> {
        return runCatching {
            val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
                ?: error("Account could not be created")
            user.updateProfile(userProfileChangeRequest { displayName = name.trim() }).await()
            db.collection("users").document(user.uid).set(
                mapOf(
                    "name" to name.trim(),
                    "email" to email.trim(),
                    "createdAt" to System.currentTimeMillis(),
                ),
            ).await()
            user
        }
    }

    suspend fun signIn(email: String, password: String): Result<FirebaseUser> {
        return runCatching {
            auth.signInWithEmailAndPassword(email.trim(), password).await().user
                ?: error("Sign-in failed")
        }
    }

    fun signOut() {
        auth.signOut()
    }
}

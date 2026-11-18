package com.ownly.app.data.repo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.ownly.app.data.model.Case
import com.ownly.app.data.model.EventTypes
import com.ownly.app.data.model.TimelineEvent
import java.util.UUID
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CaseRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private fun uid(): String = auth.currentUser?.uid ?: error("Not signed in")

    private fun cases() = db.collection("users").document(uid()).collection("cases")

    /** Live list of the user's cases, newest first; null until the first snapshot. */
    fun observeCases(): Flow<List<Case>?> = callbackFlow {
        val registration = cases()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(
                    snapshot?.documents?.mapNotNull { doc ->
                        doc.data?.let { Case.fromSnapshot(doc.id, it) }
                    } ?: emptyList(),
                )
            }
        awaitClose { registration.remove() }
    }

    suspend fun getCase(caseId: String): Case? {
        val doc = cases().document(caseId).get().await()
        return doc.data?.let { Case.fromSnapshot(doc.id, it) }
    }

    /** Live view of one case, so edits show up immediately. */
    fun observeCase(caseId: String): Flow<Case?> = callbackFlow {
        val registration = cases().document(caseId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val data = snapshot.data
                if (data != null) {
                    trySend(Case.fromSnapshot(snapshot.id, data))
                } else {
                    trySend(null)
                }
            } else {
                trySend(null)
            }
        }
        awaitClose { registration.remove() }
    }

    /** Opens a case for [productId] with an initial "Case opened" event. */
    suspend fun createCase(
        productId: String,
        productName: String,
        title: String,
    ): String {
        val now = System.currentTimeMillis()
        val id = cases().document().id
        val firstEvent = TimelineEvent(
            id = UUID.randomUUID().toString(),
            type = EventTypes.CREATED,
            notes = title.trim(),
            eventDate = now,
            createdAt = now,
        )
        val case = Case(
            id = id,
            productId = productId,
            productName = productName,
            title = title.trim(),
            createdAt = now,
            events = listOf(firstEvent),
        )
        cases().document(id).set(case.toMap()).await()
        return id
    }

    suspend fun addEvent(caseId: String, event: TimelineEvent) {
        val doc = cases().document(caseId)
        val snapshot = doc.get().await()
        val existing = snapshot.data?.let { Case.fromSnapshot(snapshot.id, it) } ?: return
        doc.set(existing.copy(events = existing.events + event).toMap()).await()
    }

    suspend fun deleteEvent(caseId: String, eventId: String) {
        val doc = cases().document(caseId)
        val snapshot = doc.get().await()
        val existing = snapshot.data?.let { Case.fromSnapshot(snapshot.id, it) } ?: return
        doc.set(existing.copy(events = existing.events.filterNot { it.id == eventId }).toMap()).await()
    }

    suspend fun setResolved(caseId: String, resolved: Boolean) {
        cases().document(caseId).update(
            mapOf(
                "resolved" to resolved,
                "resolvedAt" to if (resolved) System.currentTimeMillis() else null,
            ),
        ).await()
    }

    suspend fun deleteCase(caseId: String) {
        cases().document(caseId).delete().await()
    }
}

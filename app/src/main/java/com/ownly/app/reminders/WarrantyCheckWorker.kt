package com.ownly.app.reminders

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ownly.app.data.model.MILLIS_PER_DAY
import com.ownly.app.data.prefs.SettingsStore
import kotlinx.coroutines.tasks.await
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Daily check: notifies the user about products whose warranty end date is
 * within their chosen reminder window.
 */
class WarrantyCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext)
        if (!settings.remindersEnabled) return Result.success()

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()

        return try {
            val snapshot = FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .collection("products")
                .get()
                .await()

            val now = System.currentTimeMillis()
            snapshot.documents.forEach { doc ->
                val end = (doc.get("warrantyEndDate") as? Number)?.toLong() ?: return@forEach
                val daysLeft = ((end - now) / MILLIS_PER_DAY).toInt()
                val name = doc.getString("name")?.ifBlank { null } ?: "A product"

                val inWindow = daysLeft in 0..settings.leadDays
                if (inWindow && !settings.wasNotifiedToday(doc.id)) {
                    WarrantyNotifier.notify(applicationContext, doc.id, name, daysLeft)
                    settings.markNotifiedToday(doc.id)
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

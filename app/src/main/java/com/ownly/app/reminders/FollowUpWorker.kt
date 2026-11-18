package com.ownly.app.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Fires on the day the user asked to follow up on a case and posts a
 * notification that deep-links back to that case.
 */
class FollowUpWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val caseId = inputData.getString(KEY_CASE_ID) ?: return Result.success()
        val caseTitle = inputData.getString(KEY_CASE_TITLE).orEmpty()
        val productName = inputData.getString(KEY_PRODUCT_NAME).orEmpty()

        WarrantyNotifier.notifyFollowUp(
            context = applicationContext,
            caseId = caseId,
            caseTitle = caseTitle.ifBlank { "your case" },
            productName = productName,
        )
        return Result.success()
    }

    companion object {
        const val KEY_CASE_ID = "case_id"
        const val KEY_CASE_TITLE = "case_title"
        const val KEY_PRODUCT_NAME = "product_name"
    }
}

package com.ownly.app.reminders

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Schedules the daily warranty check and one-off case follow-ups. */
object ReminderScheduler {

    private const val UNIQUE_DAILY_WORK = "ownly_warranty_daily_check"
    private const val FOLLOW_UP_PREFIX = "ownly_followup_"

    /** Remind at 09:00 local time on the chosen day. */
    private const val REMIND_HOUR = 9
    private const val MIN_DELAY_MS = 60_000L

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<WarrantyCheckWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            // First run shortly after setup, then roughly daily.
            .setInitialDelay(10, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_DAILY_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_DAILY_WORK)
    }

    /** Used by the "Check for reminders now" button in Settings. */
    fun runCheckNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<WarrantyCheckWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    // ---- Case follow-ups ----

    /**
     * Schedules (or replaces) the follow-up reminder for [caseId].
     * [dateMillis] is the date picked in the app; the reminder fires at 09:00
     * on that local day. Dates in the past fire after one minute so the flow
     * can be demonstrated.
     */
    fun scheduleFollowUp(
        context: Context,
        caseId: String,
        caseTitle: String,
        productName: String,
        dateMillis: Long,
    ) {
        val request = OneTimeWorkRequestBuilder<FollowUpWorker>()
            .setInitialDelay(followUpDelay(dateMillis), TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    FollowUpWorker.KEY_CASE_ID to caseId,
                    FollowUpWorker.KEY_CASE_TITLE to caseTitle,
                    FollowUpWorker.KEY_PRODUCT_NAME to productName,
                ),
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            FOLLOW_UP_PREFIX + caseId,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelFollowUp(context: Context, caseId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(FOLLOW_UP_PREFIX + caseId)
    }

    /**
     * [selectedMillis] is midday on the chosen calendar day (that is how the
     * app stores dates); the reminder fires at 09:00 local on that same day.
     */
    private fun followUpDelay(selectedMillis: Long): Long {
        val picked = Calendar.getInstance().apply { timeInMillis = selectedMillis }
        val local = Calendar.getInstance().apply {
            set(Calendar.YEAR, picked.get(Calendar.YEAR))
            set(Calendar.MONTH, picked.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, picked.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, REMIND_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val delay = local.timeInMillis - System.currentTimeMillis()
        return if (delay < MIN_DELAY_MS) MIN_DELAY_MS else delay
    }
}

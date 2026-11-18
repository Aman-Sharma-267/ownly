package com.ownly.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ownly.app.MainActivity
import com.ownly.app.R

/** Builds warranty and case follow-up notifications, plus their channels. */
object WarrantyNotifier {

    const val CHANNEL_ID = "warranty_reminders"
    const val FOLLOW_UP_CHANNEL_ID = "case_followups"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Warranty reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts you before a product's warranty expires."
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun ensureFollowUpChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            FOLLOW_UP_CHANNEL_ID,
            "Case follow-ups",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Reminds you to check back on a product problem."
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun notify(context: Context, productId: String, productName: String, daysLeft: Int) {
        if (!canNotify(context)) {
            return // The user has not allowed notifications yet.
        }

        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_PRODUCT_ID, productId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            productId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = when {
            daysLeft < 0 -> "$productName: warranty has ended"
            daysLeft == 0 -> "$productName: warranty ends today"
            else -> "$productName: warranty ends in $daysLeft days"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_warranty)
            .setContentTitle(title)
            .setContentText("Open Ownly to check the purchase details before it expires.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(productId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call — ignore.
        }
    }

    /** Reminder to check back on a product problem and add what happened. */
    fun notifyFollowUp(
        context: Context,
        caseId: String,
        caseTitle: String,
        productName: String,
    ) {
        if (!canNotify(context)) return

        ensureFollowUpChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_CASE_ID, caseId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            "case_$caseId".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, FOLLOW_UP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_warranty)
            .setContentTitle("Follow up: $caseTitle")
            .setContentText(
                if (productName.isBlank()) {
                    "Open Ownly to add what happened next."
                } else {
                    "$productName — open the case to add what happened next."
                },
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify("case_$caseId".hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call — ignore.
        }
    }
}

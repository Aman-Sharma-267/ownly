package com.ownly.app.data.prefs

import android.content.Context

/** Small SharedPreferences wrapper for reminder settings. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("ownly_settings", Context.MODE_PRIVATE)

    var remindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** How many days before warranty expiry to remind (7 / 15 / 30 / 45). */
    var leadDays: Int
        get() = prefs.getInt(KEY_LEAD_DAYS, 30)
        set(value) = prefs.edit().putInt(KEY_LEAD_DAYS, value).apply()

    /** Prevents notifying the same product more than once per day. */
    fun wasNotifiedToday(productId: String): Boolean =
        prefs.getInt(keyNotified(productId), -1) == currentEpochDay()

    fun markNotifiedToday(productId: String) {
        prefs.edit().putInt(keyNotified(productId), currentEpochDay()).apply()
    }

    private fun keyNotified(productId: String) = "notified_$productId"

    private fun currentEpochDay(): Int = (System.currentTimeMillis() / 86_400_000L).toInt()

    companion object {
        private const val KEY_ENABLED = "reminders_enabled"
        private const val KEY_LEAD_DAYS = "reminder_lead_days"
    }
}

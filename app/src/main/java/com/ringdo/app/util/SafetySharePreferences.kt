package com.ringdo.app.util

import android.content.Context

object SafetySharePreferences {
    private const val PREFS_NAME = "ringdo_safety_share_prefs"
    private const val KEY_ENABLED = "safety_share_enabled"
    private const val KEY_CONTACT_NAME = "safety_contact_name"
    private const val KEY_CONTACT_PHONE = "safety_contact_phone"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun getContactName(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONTACT_NAME, "") ?: ""

    fun getContactPhone(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONTACT_PHONE, "") ?: ""

    fun setContact(context: Context, name: String, phone: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONTACT_NAME, name.trim())
            .putString(KEY_CONTACT_PHONE, phone.trim())
            .apply()
    }
}

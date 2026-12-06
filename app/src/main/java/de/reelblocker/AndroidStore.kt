package de.reelblocker

import android.content.ContentResolver
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings

/** Dauerhafter Speicher über SharedPreferences (überlebt App-, Dienst- und Handy-Neustarts). */
class PrefsStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun getLong(key: String, default: Long) = prefs.getLong(key, default)
    override fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()
    override fun getInt(key: String, default: Int) = prefs.getInt(key, default)
    override fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
}

/** Echte Uhr des Handys. */
class AndroidTime(private val resolver: ContentResolver) : TimeSource {
    override fun wallMs() = System.currentTimeMillis()
    override fun elapsedMs() = SystemClock.elapsedRealtime()
    override fun bootCount() = Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT, -1)
}

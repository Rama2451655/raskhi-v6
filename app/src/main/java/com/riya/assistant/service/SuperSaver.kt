package com.riya.assistant.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * Super power saving mode for Meghana, plus the one-time "do not optimise my battery" request that keeps the
 * wake word alive when the phone's own Battery Saver / Ultra power saving is on.
 */
object SuperSaver {
    private const val PREFS = "meghana_super_saver"
    private const val K_ON = "on"
    private const val K_ASKED = "asked_battery_exemption"

    fun isOn(c: Context): Boolean =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ON, false)

    fun set(c: Context, on: Boolean) {
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_ON, on).apply()
    }

    fun isBatteryExempt(c: Context): Boolean = runCatching {
        (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName)
    }.getOrDefault(false)

    /**
     * Asks Android (once) to let Meghana run in the background without being put to sleep. This is what makes the wake
     * word keep working in Battery Saver / Ultra power saving and with the screen off.
     */
    fun requestBatteryExemptionOnce(activity: Activity) {
        val prefs = activity.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (isBatteryExempt(activity) || prefs.getBoolean(K_ASKED, false)) return
        prefs.edit().putBoolean(K_ASKED, true).apply()
        runCatching {
            @Suppress("BatteryLife")
            activity.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${activity.packageName}"))
            )
        }
    }

    /** Turns the phone's own Battery Saver on/off when the WRITE_SECURE_SETTINGS permission was granted; else false. */
    fun setSystemBatterySaver(c: Context, on: Boolean): Boolean {
        if (c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") != android.content.pm.PackageManager.PERMISSION_GRANTED) return false
        return runCatching {
            Settings.Global.putInt(c.contentResolver, "low_power", if (on) 1 else 0)
            true
        }.getOrDefault(false)
    }
}

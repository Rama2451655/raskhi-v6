package com.riya.assistant.core

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Icon

/**
 * Keeps the home-screen icon in step with the assistant's name.
 *
 * Android does not let an app rename its own installed launcher icon, so Meghana keeps ONE home-screen shortcut of her own
 * (label = the assistant's name, icon = a glowing orb with the name's first letter). The first time it is added the phone asks
 * once; after that every rename updates the label and the icon of that shortcut automatically, with no further question.
 */
object AppIdentity {
    private const val ID = "assistant_home_icon"
    private const val PREFS = "assistant_identity"
    private const val KEY_PROMPTED = "pin_prompted"

    /** Round orb icon: gradient background and the first letter of the name. Drawn full-bleed so it also works as an adaptive icon. */
    fun iconBitmap(name: String, size: Int = 432): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), Color.parseColor("#0EA5E9"), Color.parseColor("#7C3AED"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = size * 0.035f; color = Color.argb(150, 255, 255, 255)
        }
        c.drawCircle(size / 2f, size / 2f, size * 0.30f, ring)
        val letter = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "A"
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = size * 0.34f; textAlign = Paint.Align.CENTER; isFakeBoldText = true
        }
        c.drawText(letter, size / 2f, size / 2f - (text.descent() + text.ascent()) / 2f, text)
        return bmp
    }

    private fun shortcut(ctx: Context, name: String): ShortcutInfo {
        val launch = Intent(ctx, com.riya.assistant.MainActivity::class.java).setAction(Intent.ACTION_MAIN)
        return ShortcutInfo.Builder(ctx, ID)
            .setShortLabel(name)
            .setLongLabel("Talk to $name")
            .setIcon(Icon.createWithAdaptiveBitmap(iconBitmap(name)))
            .setIntent(launch)
            .build()
    }

    /** Updates the long-press shortcut and the pinned home-screen icon (if the user added it) to the current name. */
    fun apply(ctx: Context, name: String) {
        runCatching {
            val sm = ctx.getSystemService(ShortcutManager::class.java) ?: return
            val sc = shortcut(ctx, name)
            sm.setDynamicShortcuts(listOf(sc))
            sm.updateShortcuts(listOf(sc))
        }
    }

    fun isPinned(ctx: Context): Boolean = runCatching {
        ctx.getSystemService(ShortcutManager::class.java)?.pinnedShortcuts?.any { it.id == ID } == true
    }.getOrDefault(false)

    /** Asks the phone (one confirmation) to add the named icon to the home screen. */
    fun requestPin(ctx: Context, name: String): Boolean = runCatching {
        val sm = ctx.getSystemService(ShortcutManager::class.java) ?: return false
        if (!sm.isRequestPinShortcutSupported) return false
        sm.requestPinShortcut(shortcut(ctx, name), null)
    }.getOrDefault(false)

    /** After a rename: refresh everything; if the icon was never added, offer it once. */
    fun onNameChanged(ctx: Context, name: String) {
        apply(ctx, name)
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!isPinned(ctx) && !prefs.getBoolean(KEY_PROMPTED, false)) {
            prefs.edit().putBoolean(KEY_PROMPTED, true).apply()
            requestPin(ctx, name)
        }
    }
}

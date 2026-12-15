package com.riya.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.riya.assistant.core.model.AssistantState

class IncomingCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        if (state != TelephonyManager.EXTRA_STATE_RINGING) {
            CallVoice.stop()
            CallVoice.restoreRinger(context)
            WakeBridge.callActive(state == TelephonyManager.EXTRA_STATE_OFFHOOK)
            WakeBridge.callEnded()   // answered, rejected, missed or hung up: stop listening for "answer / reject"
            return
        }
        WakeBridge.callRinging()     // start listening for "answer" / "reject" right now (no wake name needed)

        @Suppress("DEPRECATION")
        val rawNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()
        if (rawNumber.isBlank() && ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED && intent.hasExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).not()
        ) return
        val announcement = resolveAnnouncement(context, rawNumber)

        if (NexaOverlayService.canDrawOverlay(context)) {
            NexaOverlayService.showPopup(
                context = context,
                state = AssistantState.SPEAKING,
                headline = announcement,
                subText = "Say \"answer\" or \"reject\""
            )
        }

        CallVoice.announce(context, announcement)
    }

    private fun resolveAnnouncement(context: Context, rawNumber: String): String {
        val clean = rawNumber.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return "Incoming call."
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(clean))
            val name = context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim() else null
            }
            if (!name.isNullOrBlank()) return "Incoming call from $name."
        }
        return "Incoming call from ${clean.toCharArray().joinToString(" ")}."
    }
}

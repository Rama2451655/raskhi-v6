package com.riya.assistant.service

import android.os.Build
import android.telecom.Call
import android.telecom.InCallService

class NexaInCallService : InCallService() {

    companion object {
        @Volatile
        var instance: NexaInCallService? = null
            private set

        @Volatile
        var ringingCall: Call? = null
            private set
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (state == Call.STATE_RINGING) {
                ringingCall = call
            } else if (ringingCall === call) {
                ringingCall = null
                CallVoice.stop()
                CallVoice.restoreRinger(this@NexaInCallService)
                WakeBridge.callEnded()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        if (call.state == Call.STATE_RINGING) {
            ringingCall = call
        }
        call.registerCallback(callCallback)
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callCallback)
        if (ringingCall === call) {
            ringingCall = null
        }
        super.onCallRemoved(call)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        ringingCall = null
        super.onDestroy()
    }

    fun answerRingingCallNow(): Boolean {
        val target = ringingCall ?: calls.firstOrNull { it.state == Call.STATE_RINGING } ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                target.answer(0)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    /** Ends the current call (active, dialing or on hold); a ringing call is rejected. */
    fun endCurrentCallNow(): Boolean {
        val target = calls.firstOrNull { it.state == Call.STATE_ACTIVE }
            ?: calls.firstOrNull { it.state == Call.STATE_DIALING || it.state == Call.STATE_CONNECTING }
            ?: calls.firstOrNull { it.state == Call.STATE_HOLDING }
            ?: calls.firstOrNull { it.state == Call.STATE_RINGING }
            ?: return false
        return runCatching {
            if (target.state == Call.STATE_RINGING) target.reject(false, null) else target.disconnect()
            true
        }.getOrDefault(false)
    }

    fun hasLiveCall(): Boolean = calls.isNotEmpty()

    fun setSpeakerNow(on: Boolean): Boolean {
        if (calls.isEmpty()) return false
        return runCatching {
            @Suppress("DEPRECATION")
            setAudioRoute(if (on) android.telecom.CallAudioState.ROUTE_SPEAKER else android.telecom.CallAudioState.ROUTE_EARPIECE)
            true
        }.getOrDefault(false)
    }

    fun setMuteNow(mute: Boolean): Boolean {
        if (calls.isEmpty()) return false
        return runCatching { setMuted(mute); true }.getOrDefault(false)
    }

    fun rejectRingingCallNow(): Boolean {
        val target = ringingCall ?: calls.firstOrNull { it.state == Call.STATE_RINGING } ?: return false
        return runCatching {
            target.reject(false, null)
            true
        }.getOrDefault(false)
    }
}

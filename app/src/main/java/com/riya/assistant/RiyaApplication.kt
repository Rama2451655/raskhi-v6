package com.riya.assistant

import android.app.Application
import android.util.Log

class RiyaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.riya.assistant.ai.AssistantMemory.init(this)
        com.riya.assistant.ai.WakeVariantStore.init(this)
        com.riya.assistant.service.CallVoice.warmUp(this)
        val telephony = getSystemService(TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
        @Suppress("DEPRECATION")
        val idle = runCatching { telephony?.callState == android.telephony.TelephonyManager.CALL_STATE_IDLE }.getOrDefault(false)
        if (idle) com.riya.assistant.service.CallVoice.restoreRinger(this)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("MeghanaCrashGuard", "Uncaught exception on ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}

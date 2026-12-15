package com.riya.assistant.service

import android.content.Context

/**
 * Keeps Meghana out of the way of payment and banking apps.
 *
 * Those apps refuse to work (or block taps, or show "screen overlay detected") when another app draws over them,
 * reads their screen or injects touches. While one of them is on screen, Meghana therefore:
 *  - removes and never shows its pop-up / glow overlay,
 *  - does not read the screen, tap, swipe, scroll or take screenshots,
 *  - ignores the wake word (nothing is listened to or acted on during a payment),
 *  - and the screen agent flatly refuses to operate them.
 * Switch off in Settings > Payment apps if you really want the old behaviour.
 */
object PaymentGuard {
    private const val PREFS = "nexa_payment_guard"
    private const val KEY_SAFE_MODE = "safe_mode"

    /** Set by the accessibility service from real window changes: true while a payment/banking app is in front. */
    @Volatile
    var paymentOnScreen: Boolean = false

    /** Set while the user has tapped "Pause for payment" (see [PaymentPause]). */
    @Volatile
    var manualPause: Boolean = false

    fun isEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SAFE_MODE, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SAFE_MODE, enabled).apply()
        if (!enabled) paymentOnScreen = false
    }

    /** True when Meghana must stay completely hands-off right now. */
    fun blocked(context: Context): Boolean = manualPause || (paymentOnScreen && isEnabled(context))

    private val known = setOf(
        // UPI and wallets
        "com.google.android.apps.nbu.paisa.user",   // Google Pay
        "com.phonepe.app", "com.phonepe.simulator",
        "net.one97.paytm", "in.org.npci.upiapp",      // Paytm, BHIM
        "com.dreamplug.androidapp",                   // CRED
        "com.freecharge.android", "com.mobikwik_new",
        "in.amazon.mShop.android.shopping.pay", "com.amazon.pay",
        "com.truecaller", // UPI inside Truecaller
        "com.whatsapp.payments",
        "com.google.android.apps.walletnfcrel",        // Google Wallet
        "com.samsung.android.spay",
        "com.paypal.android.p2pmobile", "com.venmo", "com.squareup.cash",
        // Banks (the pattern below catches most others)
        "com.sbi.lotusintouch", "com.sbi.SBIFreedomPlus", "com.snapwork.hdfc",
        "com.csam.icici.bank.imobile", "com.axis.mobile", "com.msf.kbank.mobile"
    )

    private val pattern = Regex(
        """(^|\.)(upi|bhim|phonepe|paytm|paisa|npci|mobikwik|freecharge|netbanking|mobilebanking|banking)(\.|$)|bank|wallet|\.pay(\.|$)|\.payments?(\.|$)""",
        RegexOption.IGNORE_CASE
    )

    fun isPaymentPackage(pkg: String): Boolean {
        if (pkg.isBlank()) return false
        if (pkg in known) return true
        return pattern.containsMatchIn(pkg)
    }
}

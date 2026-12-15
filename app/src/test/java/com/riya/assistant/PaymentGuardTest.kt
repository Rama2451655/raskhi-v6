package com.riya.assistant

import com.riya.assistant.service.PaymentGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentGuardTest {
    @Test fun paymentAppsAreProtected() {
        assertTrue(PaymentGuard.isPaymentPackage("com.google.android.apps.nbu.paisa.user"))
        assertTrue(PaymentGuard.isPaymentPackage("com.phonepe.app"))
        assertTrue(PaymentGuard.isPaymentPackage("net.one97.paytm"))
        assertTrue(PaymentGuard.isPaymentPackage("in.org.npci.upiapp"))
        assertTrue(PaymentGuard.isPaymentPackage("com.sbi.lotusintouch"))
        assertTrue(PaymentGuard.isPaymentPackage("com.somebank.mobile"))
    }
    @Test fun normalAppsAreNot() {
        assertFalse(PaymentGuard.isPaymentPackage("com.google.android.youtube"))
        assertFalse(PaymentGuard.isPaymentPackage("com.whatsapp"))
        assertFalse(PaymentGuard.isPaymentPackage("com.instagram.android"))
        assertFalse(PaymentGuard.isPaymentPackage(""))
    }
}

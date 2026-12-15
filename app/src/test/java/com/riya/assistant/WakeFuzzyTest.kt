package com.riya.assistant

import com.riya.assistant.ai.WakeFuzzy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WakeFuzzyTest {
    @Test fun mispronouncedNamesWake() {
        for (n in listOf("rakshi", "rakhi", "raakshi", "rakshee", "raksi", "rak shi", "hey rakhi", "ok raakshi")) {
            assertEquals("failed for $n", "", WakeFuzzy.matchLeadingName(n, "Rakshi"))
        }
    }
    @Test fun commandAfterNameIsKept() {
        assertEquals("open youtube", WakeFuzzy.matchLeadingName("hey rakhi open youtube", "Rakshi"))
    }
    @Test fun ordinaryWordsDoNotWake() {
        for (n in listOf("open youtube", "make a call", "rocks", "racks please", "rugs", "music please", "next song")) {
            assertNull("false wake for $n", WakeFuzzy.matchLeadingName(n, "Rakshi"))
        }
    }
}

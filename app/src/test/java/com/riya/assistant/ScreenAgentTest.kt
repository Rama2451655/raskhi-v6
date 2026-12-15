package com.riya.assistant

import com.riya.assistant.ai.ScreenAgent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenAgentTest {
    @Test fun tasksTrigger() {
        assertTrue(ScreenAgent.looksLikeScreenTask("find a biryani place on swiggy and add it to cart"))
        assertTrue(ScreenAgent.looksLikeScreenTask("agent post this photo on instagram"))
        assertTrue(ScreenAgent.looksLikeScreenTask("download the latest invoice from my email"))
    }
    @Test fun questionsDoNot() {
        assertFalse(ScreenAgent.looksLikeScreenTask("what is the capital of france"))
        assertFalse(ScreenAgent.looksLikeScreenTask("explain how to send an email"))
        assertFalse(ScreenAgent.looksLikeScreenTask("hello there"))
    }
    @Test fun youtubeAndWhatsApp() {
        assertTrue(ScreenAgent.looksLikeScreenTask("subscribe to this channel"))
        assertTrue(ScreenAgent.looksLikeScreenTask("skip the ad"))
        assertTrue(ScreenAgent.looksLikeScreenTask("reply to ravi saying ok on whatsapp"))
        assertTrue(ScreenAgent.looksLikeScreenTask("read my last whatsapp message from amma"))
        assertFalse(ScreenAgent.looksLikeScreenTask("what is youtube"))
    }
}

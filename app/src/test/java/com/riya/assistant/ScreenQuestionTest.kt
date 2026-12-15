package com.riya.assistant

import com.riya.assistant.ai.ScreenQuestionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenQuestionTest {
    private fun p(s: String) = ScreenQuestionParser.parse(s)

    @Test fun summarizeAndExplain() {
        for (s in listOf("what's on my screen", "What is on the screen", "what am I looking at", "summarize this page", "summarise this", "what does this screen say"))
            assertTrue("summary: $s", p(s)!!.startsWith("Briefly tell the user"))
        assertTrue(p("explain this screen")!!.startsWith("Explain"))
    }

    @Test fun readAndTranslate() {
        assertTrue(p("read my screen")!!.startsWith("Read out"))
        assertTrue(p("read this page out loud")!!.startsWith("Read out"))
        assertTrue(p("translate this screen to telugu")!!.contains("into Telugu"))
        assertTrue(p("translate this page")!!.contains("into English"))
    }

    @Test fun freeQuestions() {
        assertEquals("Using the screen text, answer: who sent the last message", p("on my screen, who sent the last message"))
        assertEquals("Using the screen text, answer: what is the total amount", p("what is the total amount on this screen"))
        assertEquals("Using the screen text, answer: find the delivery date", p("find the delivery date on this page"))
        assertTrue(p("Hey Rakshi, what's on my screen")!!.startsWith("Briefly"))
    }

    @Test fun doesNotStealOtherCommands() {
        for (s in listOf("take a screenshot", "turn off screen", "rotate screen", "read my notifications", "read my shopping list",
                "open youtube", "what is the capital of india", "screen brightness up", "call ravi", "what's the time"))
            assertNull("should not match: $s", p(s))
    }
}

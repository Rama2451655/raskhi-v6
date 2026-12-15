package com.riya.assistant

import com.riya.assistant.ai.PercentMode
import com.riya.assistant.ai.SmartCommandParser
import com.riya.assistant.ai.SmartIntent
import com.riya.assistant.ai.SmartTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SmartCommandsTest {

    // Friday 11 Dec 2026, 10:00
    private val now = LocalDateTime.of(2026, 12, 11, 10, 0)
    private fun p(s: String) = SmartCommandParser.parse(s, now)

    @Test fun reminderRelative() {
        val r = p("remind me to drink water in 20 minutes") as SmartIntent.Reminder
        assertEquals("drink water", r.task)
        assertEquals(now.plusMinutes(20), r.at)
        val h = p("Remind me to call Ravi in 2 hours") as SmartIntent.Reminder
        assertEquals("call ravi", h.task); assertEquals(now.plusHours(2), h.at)
        val half = p("remind me to check the oven in half an hour") as SmartIntent.Reminder
        assertEquals(now.plusMinutes(30), half.at)
        val word = p("remind me to stretch in ten minutes") as SmartIntent.Reminder
        assertEquals(now.plusMinutes(10), word.at)
    }

    @Test fun reminderClock() {
        val r = p("remind me to call mom at 6 pm") as SmartIntent.Reminder
        assertEquals("call mom", r.task); assertEquals(LocalDateTime.of(2026, 12, 11, 18, 0), r.at)
        val past = p("remind me to pay rent at 9 am") as SmartIntent.Reminder
        assertEquals(LocalDateTime.of(2026, 12, 12, 9, 0), past.at) // 9 am already passed -> tomorrow
        val bare = p("remind me to take medicine at 5") as SmartIntent.Reminder
        assertEquals(LocalDateTime.of(2026, 12, 11, 17, 0), bare.at) // next 5 o'clock is 5 pm
        val tm = p("remind me tomorrow at 7:30 am to go for a walk") as SmartIntent.Reminder
        assertEquals("go for a walk", tm.task); assertEquals(LocalDateTime.of(2026, 12, 12, 7, 30), tm.at)
        val tonight = p("remind me to lock the gate tonight") as SmartIntent.Reminder
        assertEquals("lock the gate", tonight.task); assertEquals(LocalDateTime.of(2026, 12, 11, 21, 0), tonight.at)
        val payFirst = p("remind me to pay 500 to ravi at 5 pm") as SmartIntent.Reminder
        assertEquals("pay 500 to ravi", payFirst.task)
        val dflt = p("remind me to stand up") as SmartIntent.Reminder
        assertEquals(now.plusMinutes(10), dflt.at)
        val setR = p("set a reminder to submit report tomorrow") as SmartIntent.Reminder
        assertEquals("submit report", setR.task); assertEquals(LocalDateTime.of(2026, 12, 12, 9, 0), setR.at)
    }

    @Test fun emi() {
        val e = p("EMI for 5 lakh at 9 percent for 5 years") as SmartIntent.Emi
        assertEquals(500000.0, e.principal, 0.01); assertEquals(9.0, e.annualRatePct, 0.0); assertEquals(60, e.months)
        val m = SmartTools.emi(e.principal, e.annualRatePct, e.months)
        assertEquals(10379.0, m, 1.0) // standard bank value ≈ ₹10,379
        assertTrue(SmartTools.emiReply(e).contains("₹10,379"))
        val k = p("what is the emi on 50k at 12% for 12 months") as SmartIntent.Emi
        assertEquals(50000.0, k.principal, 0.01); assertEquals(12, k.months)
    }

    @Test fun percent() {
        val g = p("18 percent GST on 5000") as SmartIntent.Percent
        assertEquals(PercentMode.ADD, g.mode); assertEquals("GST", g.label)
        assertEquals("18% GST on ₹5,000 is ₹900. Total ₹5,900.", SmartTools.percentReply(g))
        val of = p("what is 15% of 2400") as SmartIntent.Percent
        assertEquals("15% of ₹2,400 is ₹360.", SmartTools.percentReply(of))
        val off = p("20 percent off 1500") as SmartIntent.Percent
        assertEquals(PercentMode.SUBTRACT, off.mode)
        assertTrue(SmartTools.percentReply(off).endsWith("You pay ₹1,200."))
    }

    @Test fun inrFormatting() {
        assertEquals("₹12,34,567.50", SmartTools.inr(1234567.5))
        assertEquals("₹999", SmartTools.inr(999.0))
        assertEquals("₹1,00,000", SmartTools.inr(100000.0))
        assertEquals(10_000_000.0, SmartCommandParser.parseAmount("1 crore")!!, 0.0)
    }

    @Test fun daysUntil() {
        val x = p("how many days until christmas") as SmartIntent.DaysUntil
        assertEquals(LocalDate.of(2026, 12, 25), x.target)
        assertEquals("14 days until Christmas.", SmartTools.daysUntilReply(x, now.toLocalDate()))
        val d = p("days left until 15 august") as SmartIntent.DaysUntil
        assertEquals(LocalDate.of(2027, 8, 15), d.target)
        val ny = p("how many days to new year") as SmartIntent.DaysUntil
        assertEquals(LocalDate.of(2027, 1, 1), ny.target)
    }

    @Test fun listsNavSms() {
        assertEquals(SmartIntent.ReadList("shopping"), p("read my shopping list"))
        assertEquals(SmartIntent.ReadList("shopping"), p("what's on my shopping list"))
        assertEquals(SmartIntent.ReadList("reminder"), p("what are my reminders"))
        assertEquals(SmartIntent.ClearList("shopping"), p("clear my shopping list"))
        assertEquals(SmartIntent.Navigate("hanamkonda bus stand", "d"), p("navigate to Hanamkonda bus stand"))
        assertEquals(SmartIntent.Navigate("charminar", "w"), p("directions to charminar by walk"))
        assertEquals(SmartIntent.Navigate("kazipet station", "l"), p("take me to kazipet station on bike"))
        assertEquals(SmartIntent.SendSms("ravi", "I'm on my way"), p("text Ravi saying I'm on my way"))
        assertEquals(SmartIntent.SendSms("mom", "Reached"), p("send sms to mom saying reached"))
    }

    @Test fun modesAndMisc() {
        assertEquals(SmartIntent.RingerMode("dnd_on"), p("turn on do not disturb"))
        assertEquals(SmartIntent.RingerMode("dnd_off"), p("do not disturb off"))
        assertEquals(SmartIntent.RingerMode("silent"), p("silent mode"))
        assertEquals(SmartIntent.RingerMode("vibrate"), p("put phone on vibrate"))
        assertEquals(SmartIntent.RingerMode("normal"), p("ring mode"))
        assertEquals(SmartIntent.ReadNotifications, p("read my notifications"))
        assertEquals(SmartIntent.ReadNotifications, p("who messaged me"))
        assertEquals(SmartIntent.RepeatLast, p("say that again"))
        assertEquals(SmartIntent.SpeechSpeed("slower"), p("speak slower"))
        assertEquals(SmartIntent.SpeechSpeed("faster"), p("talk faster"))
        assertEquals(SmartIntent.Routine("morning"), p("start my day"))
        assertEquals(SmartIntent.Routine("night"), p("good night"))
        assertEquals(SmartIntent.Help, p("what can you do"))
        assertEquals(SmartIntent.Help, p("Hey Rakshi, what can you do?"))
    }

    @Test fun doesNotStealOtherCommands() {
        for (s in listOf("call ravi", "open youtube", "play believer", "pay 250 to ravi on phonepe", "volume up",
                "set timer for 5 minutes", "whatsapp ravi saying hi", "take a note buy milk", "what is the capital of india",
                "flashlight on", "show notifications", "type hello", "go home", "send")) {
            assertNull("should not match: $s", p(s))
        }
    }

    @Test fun spokenTimes() {
        assertEquals("in 20 minutes", SmartTools.whenSpoken(now.plusMinutes(20), now))
        assertEquals("at 6:00 PM today", SmartTools.whenSpoken(LocalDateTime.of(2026, 12, 11, 18, 0), now))
        assertEquals("at 7:30 AM tomorrow", SmartTools.whenSpoken(LocalDateTime.of(2026, 12, 12, 7, 30), now))
        assertEquals(0.89f, SmartTools.nextSpeechRate(1.04f, "slower"), 0.001f)
    }
}

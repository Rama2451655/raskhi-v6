package com.riya.assistant

import com.riya.assistant.ai.AiEngineRouter
import com.riya.assistant.ai.CommandIntent
import com.riya.assistant.ai.WakeMatchResult
import com.riya.assistant.core.model.RiyaSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {
    private val router = AiEngineRouter()
    private val settings = RiyaSettings(assistantName = "Rakshi")

    @Test
    fun matchesNexaWakePhrases() {
        assertTrue(router.matchWakePhrase("Rakshi", settings) is WakeMatchResult.WakeOnly)
        assertTrue(router.matchWakePhrase("Hey Rakshi", settings) is WakeMatchResult.WakeOnly)
        assertTrue(router.matchWakePhrase("Ok Rakshi", settings) is WakeMatchResult.WakeOnly)

        val withCmd = router.matchWakePhrase("Hey Rakshi, open YouTube", settings) as WakeMatchResult.WakeWithCommand
        assertEquals("open YouTube", withCmd.command)
    }

    @Test
    fun parsesAllCoreIntents() {
        assertTrue(router.parseIntent("lock them", settings) is CommandIntent.LockPhone)
        assertTrue(router.parseIntent("open lock", settings) is CommandIntent.UnlockPhone)
        assertTrue(router.parseIntent("answer call", settings) is CommandIntent.AnswerIncomingCall)
        assertTrue(router.parseIntent("reject call", settings) is CommandIntent.RejectIncomingCall)
        assertTrue(router.parseIntent("start typing", settings) is CommandIntent.DictateText)
        assertTrue(router.parseIntent("send", settings) is CommandIntent.SendActiveMessage)
        assertTrue(router.parseIntent("next", settings) is CommandIntent.MediaAction)
        assertTrue(router.parseIntent("go home", settings) is CommandIntent.NavigateHome)
        assertTrue(router.parseIntent("go back", settings) is CommandIntent.NavigateBack)

        val openApp = router.parseIntent("open Spotify", settings) as CommandIntent.OpenApp
        assertEquals("Spotify", openApp.appName)

        val pay = router.parseIntent("pay 250 to Ravi on PhonePe", settings) as CommandIntent.UpiPayment
        assertEquals("250", pay.amount)
        assertEquals("Ravi", pay.recipient)
        assertEquals("PhonePe", pay.appName)
    }

    @Test
    fun parsesUnlockAndWhatsApp() {
        assertTrue(router.parseIntent("unlock phone", settings) is CommandIntent.UnlockPhone)
        val wa = router.parseIntent("open whatsapp vinod", settings) as CommandIntent.WhatsAppAction
        assertEquals("vinod", wa.contactOrPhone)
        val msg = router.parseIntent("whatsapp vinod saying hello", settings) as CommandIntent.WhatsAppAction
        assertEquals("vinod", msg.contactOrPhone)
        assertEquals("hello", msg.message)
        assertTrue(router.parseIntent("open whatsapp", settings) is CommandIntent.OpenApp)
    }

    private fun media(text: String) = router.parseIntent(text, settings) as CommandIntent.MediaAction

    @Test
    fun parsesNextPreviousVariants() {
        for (t in listOf("next", "Next.", "next song", "next song please", "play next", "play the next song",
            "go to next song", "skip", "skip this song", "Rakshi, next track", "hey rakshi next video")) {
            assertEquals(t, "next", media(t).command)
        }
        for (t in listOf("previous", "prev", "previous song", "go to previous song", "play previous", "previous video")) {
            assertEquals(t, "previous", media(t).command)
        }
    }

    @Test
    fun mediaTargetsAreRoutedCorrectly() {
        assertEquals("media", media("next song").target)
        assertEquals("reel", media("next reel").target)
        assertEquals("reel", media("previous short").target)
        assertEquals("any", media("next video").target)
        assertEquals("any", media("next").target)
    }

    @Test
    fun parsesPlayPause() {
        assertEquals("play", media("play").command)
        assertEquals("play", media("resume music").command)
        assertEquals("pause", media("pause").command)
        assertEquals("pause", media("pause the video").command)
        assertEquals("pause", media("stop music").command)
        assertEquals("toggle", media("toggle").command)
    }

    @Test
    fun mediaParserDoesNotHijackOtherCommands() {
        assertTrue(router.parseIntent("go back", settings) is CommandIntent.NavigateBack)
        assertTrue(router.parseIntent("open Spotify", settings) is CommandIntent.OpenApp)
        assertTrue(router.parseIntent("stop", settings) !is CommandIntent.MediaAction)
        assertTrue(router.parseIntent("what is the next planet", settings) !is CommandIntent.MediaAction)
    }

    private fun search(t: String) = router.parseIntent(t, settings) as CommandIntent.SearchInApp

    @Test
    fun parsesGoBackAndGoHomeVariants() {
        for (t in listOf("go back", "Go back.", "back", "press back", "navigate back")) {
            assertTrue(t, router.parseIntent(t, settings) is CommandIntent.NavigateBack)
        }
        for (t in listOf("go home", "Go home.", "home", "home screen", "go to home screen", "press home", "take me home")) {
            assertTrue(t, router.parseIntent(t, settings) is CommandIntent.NavigateHome)
        }
    }

    @Test
    fun parsesOpenAppVariants() {
        for (t in listOf("open chrome", "launch chrome", "open the chrome app", "Open Chrome.")) {
            val i = router.parseIntent(t, settings) as CommandIntent.OpenApp
            assertEquals(t, "chrome", i.appName.lowercase())
        }
    }

    @Test
    fun parsesSearchInAnyApp() {
        search("search cats").also { assertEquals("cats", it.query); assertEquals(null, it.appName) }
        search("search for best phones").also { assertEquals("best phones", it.query); assertEquals(null, it.appName) }
        search("search arijit songs on youtube").also { assertEquals("arijit songs", it.query); assertEquals("youtube", it.appName) }
        search("search youtube for arijit songs").also { assertEquals("arijit songs", it.query); assertEquals("youtube", it.appName) }
        search("open chrome and search for weather today").also { assertEquals("weather today", it.query); assertEquals("chrome", it.appName) }
        search("open spotify then search kesariya").also { assertEquals("kesariya", it.query); assertEquals("spotify", it.appName) }
        search("youtube search cooking videos").also { assertEquals("cooking videos", it.query); assertEquals("youtube", it.appName) }
        search("search cats on the web").also { assertEquals("web", it.appName) }
    }

    @Test
    fun searchDoesNotHijackWhatsAppOrOpen() {
        assertTrue(router.parseIntent("open whatsapp", settings) is CommandIntent.OpenApp)
        assertTrue(router.parseIntent("google chrome", settings) !is CommandIntent.SearchInApp)
    }

    @Test
    fun switchesLanguageByVoice() {
        for (t in listOf("let's continue in english", "continue in english", "speak english", "switch to english",
            "english lo matladu", "ఇంగ్లీష్ లో మాట్లాడు", "change language to english")) {
            val i = router.parseIntent(t, settings) as CommandIntent.SwitchLanguage
            assertEquals(t, "en-IN", i.languageTag)
        }
        for (t in listOf("continue in telugu", "telugu lo matladu", "తెలుగులో మాట్లాడు", "switch to telugu")) {
            val i = router.parseIntent(t, settings) as CommandIntent.SwitchLanguage
            assertEquals(t, "te-IN", i.languageTag)
        }
    }

    @Test
    fun languageSwitchDoesNotHijackOtherCommands() {
        assertTrue(router.parseIntent("search english songs", settings) !is CommandIntent.SwitchLanguage)
        assertTrue(router.parseIntent("play english songs", settings) !is CommandIntent.SwitchLanguage)
        assertTrue(router.parseIntent("translate hello to english", settings) !is CommandIntent.SwitchLanguage)
    }

    @Test
    fun teluguScriptCommandsAreUnderstood() {
        assertTrue(router.parseIntent("ఓపెన్ క్రోమ్", settings) is CommandIntent.OpenApp)
        assertTrue(router.parseIntent("నెక్స్ట్", settings) is CommandIntent.MediaAction)
        assertTrue(router.parseIntent("బ్యాక్", settings) is CommandIntent.NavigateBack)
    }

    @Test
    fun defaultLanguageIsEnglishAndTeluguGreetingMatches() {
        assertEquals("en-IN", com.riya.assistant.core.model.RiyaSettings().languageTag)
        assertEquals("Hmm, tell me", com.riya.assistant.ai.NexaLanguage.greeting("te-IN"))
    }

    @Test
    fun parsesOfflineDeviceCommands() {
        fun dev(t: String) = (router.parseIntent(t, settings) as CommandIntent.Device).action
        assertEquals("flashlight_on", dev("turn on flashlight"))
        assertEquals("flashlight_off", dev("turn off the torch"))
        assertEquals("flashlight_toggle", dev("flashlight"))
        assertEquals("volume_up", dev("volume up"))
        assertEquals("volume_down", dev("decrease volume"))
        assertEquals("volume_mute", dev("mute"))
        val v = router.parseIntent("set volume to 40 percent", settings) as CommandIntent.Device
        assertEquals("volume_set", v.action); assertEquals(40, v.arg)
        assertEquals("brightness_up", dev("increase brightness"))
        assertEquals("panel_wifi", dev("turn on wifi"))
        assertEquals("global_recents", dev("recent apps"))
    }

    @Test
    fun parsesLocalMusic() {
        val m = router.parseIntent("play believer song", settings) as CommandIntent.PlayMusic
        assertEquals("believer", m.query)
        val any = router.parseIntent("play some music on spotify", settings)
        assertTrue(any is CommandIntent.PlayMusic || any is CommandIntent.MediaAction)
        assertTrue(router.parseIntent("take screenshot", settings) is CommandIntent.TakeScreenshot)
        assertTrue(router.parseIntent("split screen youtube and whatsapp", settings) is CommandIntent.SplitScreen)
    }

    @Test
    fun closeAllAppsAndGuidePhrasesParse() {
        for (t in listOf("close all apps", "close all background apps", "clear recent apps")) {
            assertEquals(t, "global_close_all", (router.parseIntent(t, settings) as CommandIntent.Device).action)
        }
        assertTrue(router.parseIntent("unlock phone", settings) is CommandIntent.UnlockPhone)
        assertTrue(router.parseIntent("capture screen", settings) is CommandIntent.TakeScreenshot)
        assertTrue(router.parseIntent("set timer for 5 minutes", settings) is CommandIntent.SetTimer)
        assertTrue(router.parseIntent("set alarm for 6 am", settings) is CommandIntent.SetAlarm)
        assertTrue(router.parseIntent("open camera", settings) is CommandIntent.Device)
        assertTrue(router.matchWakePhrase("Hey Rakshi", settings) is WakeMatchResult.WakeOnly)
    }

    @Test
    fun parsesNaturalMusicPhrasings() {
        for (c in listOf("start playing music", "play music", "resume")) {
            assertEquals(c, "play", (router.parseIntent(c, settings) as CommandIntent.MediaAction).command)
        }
        for (c in listOf("stop music", "stop the music", "music stop", "stop playing music", "stop playing", "Rakshi, stop music")) {
            assertEquals(c, "pause", (router.parseIntent(c, settings) as CommandIntent.MediaAction).command)
        }
        val p = router.parseIntent("start playing believer", settings) as CommandIntent.PlayMusic
        assertEquals("believer", p.query)
    }

    @Test
    fun parsesSleepAndScroll() {
        for (c in listOf("silent", "Rakshi silent", "be silent", "stop listening", "go to sleep", "be quiet")) {
            assertTrue(c, router.parseIntent(c, settings) is CommandIntent.Sleep)
        }
        assertTrue(router.parseIntent("silent mode", settings) !is CommandIntent.Sleep)
        assertEquals(true, (router.parseIntent("scroll down", settings) as CommandIntent.Scroll).fingerUp)
        assertEquals(false, (router.parseIntent("scroll up", settings) as CommandIntent.Scroll).fingerUp)
        assertEquals(true, (router.parseIntent("swipe up", settings) as CommandIntent.Scroll).fingerUp)
        assertEquals(false, (router.parseIntent("hey rakshi swipe down", settings) as CommandIntent.Scroll).fingerUp)
    }

    @Test
    fun wakesOnMoreSpellings() {
        for (n in listOf("raki", "rackshi", "ruksi", "hey ruksi", "ok rackshi")) {
            assertTrue(n, router.matchWakePhrase(n, settings) is WakeMatchResult.WakeOnly)
        }
    }

    @Test
    fun parsesStopTypingAndRepeat() {
        assertTrue(router.parseIntent("stop typing", settings) is CommandIntent.StopDictation)
        assertTrue(router.parseIntent("repeat that", settings) is CommandIntent.RepeatLast)
        assertTrue(router.parseIntent("Rakshi, say that again", settings) is CommandIntent.RepeatLast)
    }

    @Test
    fun parsesPolitePhrasingAndFixes() {
        assertTrue(router.parseIntent("can you please open youtube", settings) is CommandIntent.OpenApp)
        assertEquals("pause", (router.parseIntent("could you stop the music", settings) as CommandIntent.MediaAction).command)
        assertTrue(router.parseIntent("lock the phone", settings) is CommandIntent.LockPhone)
        assertEquals(null, (router.parseIntent("unlock my phone", settings) as CommandIntent.UnlockPhone).spokenPassphrase)
        val wa = router.parseIntent("open whatsapp and send hello to vinod", settings) as CommandIntent.WhatsAppAction
        assertEquals("vinod", wa.contactOrPhone)
        assertEquals("hello", wa.message)
        assertTrue(router.parseIntent("can you hear me", settings) is CommandIntent.AiPrompt)
    }

    @Test
    fun parsesCloseApp() {
        for (c in listOf("close this app", "close the app", "close app", "exit this app", "Rakshi, close the current app", "can you please close this app")) {
            assertTrue(c, router.parseIntent(c, settings) is CommandIntent.CloseApp)
        }
        assertTrue(router.parseIntent("close all apps", settings) is CommandIntent.Device)
    }

    @Test
    fun parsesCloseNamedApp() {
        assertEquals("whatsapp", (router.parseIntent("close whatsapp", settings) as CommandIntent.CloseNamedApp).appName)
        assertEquals("youtube", (router.parseIntent("Rakshi, please close the youtube app", settings) as CommandIntent.CloseNamedApp).appName)
        assertEquals("pause", (router.parseIntent("stop music", settings) as CommandIntent.MediaAction).command)
        assertTrue(router.parseIntent("close this app", settings) is CommandIntent.CloseApp)
    }

    @Test
    fun parsesAlarmTimerNotificationsAndNotes() {
        assertEquals("alarm_dismiss", (router.parseIntent("stop the alarm", settings) as CommandIntent.PhoneAction).kind)
        assertEquals("alarm_snooze", (router.parseIntent("snooze", settings) as CommandIntent.PhoneAction).kind)
        assertEquals("timer_dismiss", (router.parseIntent("cancel the timer", settings) as CommandIntent.PhoneAction).kind)
        assertEquals("clear_notifications", (router.parseIntent("clear my notifications", settings) as CommandIntent.PhoneAction).kind)
        assertEquals("buy milk", (router.parseIntent("save a note buy milk", settings) as CommandIntent.AddNote).content)
        assertEquals("pause", (router.parseIntent("stop music", settings) as CommandIntent.MediaAction).command)
    }

    @Test
    fun parsesSeekAndEdit() {
        assertEquals(10, (router.parseIntent("fast forward", settings) as CommandIntent.MediaSeek).seconds)
        assertEquals(30, (router.parseIntent("forward 30 seconds", settings) as CommandIntent.MediaSeek).seconds)
        assertEquals(-10, (router.parseIntent("rewind", settings) as CommandIntent.MediaSeek).seconds)
        assertEquals(-120, (router.parseIntent("rewind 2 minutes", settings) as CommandIntent.MediaSeek).seconds)
        assertEquals(-15, (router.parseIntent("go back 15 seconds", settings) as CommandIntent.MediaSeek).seconds)
        assertTrue(router.parseIntent("go back", settings) is CommandIntent.NavigateBack)
        assertEquals("select_all", (router.parseIntent("select all", settings) as CommandIntent.EditAction).kind)
        assertEquals("paste", (router.parseIntent("Rakshi, paste", settings) as CommandIntent.EditAction).kind)
    }

    @Test
    fun parsesCallControl() {
        for (c in listOf("end call", "hang up", "end the call", "Rakshi, hang up")) {
            assertEquals(c, "end", (router.parseIntent(c, settings) as CommandIntent.CallControl).kind)
        }
        assertEquals("speaker_on", (router.parseIntent("turn on speaker", settings) as CommandIntent.CallControl).kind)
        assertEquals("speaker_on", (router.parseIntent("speaker on", settings) as CommandIntent.CallControl).kind)
        assertEquals("speaker_off", (router.parseIntent("turn off the speaker", settings) as CommandIntent.CallControl).kind)
        assertEquals("mute", (router.parseIntent("mute call", settings) as CommandIntent.CallControl).kind)
        assertEquals("unmute", (router.parseIntent("unmute my mic", settings) as CommandIntent.CallControl).kind)
        assertTrue(router.parseIntent("mute", settings) is CommandIntent.Device)
    }

    @Test
    fun normalSentencesAreNotCommands() {
        for (c in listOf("close the door", "quit smoking tips", "exit strategy for startups", "kill process in linux",
            "call of duty game", "that is a mute point", "mute the group chat on whatsapp", "can you hear me", "stop the car")) {
            assertTrue(c, router.parseIntent(c, settings) is CommandIntent.AiPrompt)
        }
        assertTrue(router.parseIntent("mute", settings) is CommandIntent.Device)
        assertTrue(router.parseIntent("mute the phone", settings) is CommandIntent.Device)
    }
}

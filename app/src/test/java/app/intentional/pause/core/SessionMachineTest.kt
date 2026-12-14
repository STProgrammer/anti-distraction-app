package app.intentional.pause.core

import org.junit.Assert.*
import org.junit.Test

class SessionMachineTest {
    private var now = 1000L
    private fun immediate() = SessionMachine { now }.apply { configure(WarningOptions(countdownSeconds = 0)) }

    @Test fun countdownAndReminderUseSeparateClocks() {
        val s = SessionMachine { now }
        s.foreground("Instagram", true)
        now += 4999
        assertFalse(s.approve("Read"))
        now++
        assertTrue(s.approve("Read"))
        now += 240000
        s.interrupt()
        now += 600000
        s.foreground("Instagram", true)
        assertEquals(60000L, s.remainingActiveMillis())
        now += 60000
        s.checkReminder()
        assertTrue(s.reminding)
        assertFalse(s.counting)
        s.interrupt(); now += 900000; s.foreground("Instagram", true)
        assertTrue(s.reminding)
        s.continueReminder()
        assertEquals("Read", s.reason)
        assertEquals(300000L, s.remainingActiveMillis())
        s.foreground("YouTube", true)
        assertNull(s.reason)
        assertTrue(s.prompting)
        assertFalse(s.approve("Watch"))
    }

    @Test fun changingSettingsReevaluatesTheActiveInterval() {
        val s = immediate()
        s.foreground("a", true); s.approve("Read")
        now += 75000
        val shorter = WarningOptions(intervalMinutes = 1)
        s.configure(shorter); s.checkReminder()
        assertTrue(s.reminding)
        s.configure(shorter.copy(reminders = false))
        assertTrue(s.counting); assertFalse(s.reminding)
        now += 900000
        s.configure(shorter)
        assertEquals(60000L, s.remainingActiveMillis())
    }

    @Test fun substitutionPreservesUserTextLiterally() {
        val custom = WarningOptions(reminderText = "[app]: [your choice] / [your choice]")
        assertEquals("News: [app] / [app]", custom.message("News", "[app]"))
    }
    @Test fun firstOpenNeedsAnAnswer() {
        val s = immediate(); s.foreground("instagram", true)
        assertTrue(s.prompting); assertFalse(s.counting)
        assertTrue(s.approve("Read")); assertTrue(s.counting); assertFalse(s.prompting)
    }
    @Test fun repeatedEventsDoNotRepeatPromptOrOverlap() {
        val s = immediate(); s.foreground("a", true); s.approve("Read")
        repeat(100) { s.foreground("a", true) }
        assertTrue(s.counting); assertEquals("a", s.app); assertFalse(s.approve("Read"))
    }
    @Test fun switchingMonitoredAppsAlwaysNeedsSeparateApproval() {
        val s = immediate(); s.foreground("a", true); s.approve("Read"); s.foreground("b", true)
        assertTrue(s.prompting); assertFalse(s.counting)
        s.approve("Read"); s.foreground("a", true)
        assertTrue(s.prompting)
    }
    @Test fun homeAndReturnBeginAnotherSession() {
        val s = immediate(); s.foreground("a", true); s.approve("Read"); s.foreground("launcher", false)
        assertNull(s.app); assertFalse(s.counting)
        s.foreground("a", true); assertTrue(s.prompting)
    }
    @Test fun temporarySystemWindowPausesWithoutLosingIntention() {
        val s = immediate(); s.foreground("a", true); s.approve("Read"); s.interrupt()
        assertFalse(s.counting); assertFalse(s.prompting)
        s.foreground("a", true); assertTrue(s.counting); assertFalse(s.prompting)
    }
    @Test fun interruptedPromptCannotBeApprovedAndReturnsSafely() {
        val s = immediate(); s.foreground("a", true); s.interrupt()
        assertFalse(s.approve("Read")); s.foreground("a", true); assertTrue(s.prompting)
    }
    @Test fun lockOrDisabledMonitoringClearsApproval() {
        val s = immediate(); s.foreground("a", true); s.approve("Read"); s.leave()
        assertFalse(s.counting); s.foreground("a", true); assertTrue(s.prompting)
    }
    @Test fun rapidSwitchingHasOnlyOneOwner() {
        val s = immediate()
        repeat(1000) { s.foreground("app-${it % 3}", true); assertTrue(s.prompting); s.approve("Read"); assertTrue(s.counting) }
        assertEquals("app-0", s.app)
    }
}

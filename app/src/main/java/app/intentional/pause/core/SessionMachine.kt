package app.intentional.pause.core

/** All transitions run on the service's main thread. Durations use a monotonic clock. */
class SessionMachine(private val now: () -> Long) {
    var app: String? = null
        private set
    var reason: String? = null
        private set
    var interrupted = false
        private set
    private var reminderPending = false
    private var activeSince: Long? = null
    private var accumulated = 0L
    private var openedAt = 0L
    private var options = WarningOptions()

    val counting get() = app != null && reason != null && !interrupted && !reminderPending
    val prompting get() = app != null && reason == null && !interrupted
    val reminding get() = reminderPending && !interrupted
    val unlockAt get() = openedAt + options.countdownSeconds * 1000L

    fun configure(value: WarningOptions) {
        if (value.reminders != options.reminders) {
            reminderPending = false
            accumulated = 0
            activeSince = null
        }
        options = value
        resumeClock()
    }

    fun foreground(pkg: String, monitored: Boolean) {
        if (!monitored) { leave(); return }
        if (pkg != app) {
            leave()
            app = pkg
            openedAt = now()
        }
        interrupted = false
        resumeClock()
    }

    fun approve(choice: String): Boolean {
        if (!prompting || now() < unlockAt || choice.isBlank()) return false
        reason = choice
        resumeClock()
        return true
    }

    private fun resumeClock() {
        if (options.reminders && counting && activeSince == null) activeSince = now()
    }

    fun remainingActiveMillis(): Long? = activeSince?.let {
        (options.intervalMinutes * 60_000L - accumulated - (now() - it)).coerceAtLeast(0)
    }

    fun checkReminder() {
        if (remainingActiveMillis() == 0L) {
            reminderPending = true
            activeSince = null
        }
    }

    fun continueReminder() {
        if (!reminding) return
        reminderPending = false
        accumulated = 0
        resumeClock()
    }

    fun interrupt() {
        activeSince?.let { accumulated += now() - it }
        activeSince = null
        interrupted = true
    }

    fun leave() {
        app = null
        reason = null
        interrupted = false
        reminderPending = false
        activeSince = null
        accumulated = 0
    }
}

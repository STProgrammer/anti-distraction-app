package app.intentional.pause.core

data class WarningOptions(
    val countdownSeconds: Int = 5,
    val initialText: String = INITIAL_TEXT,
    val reminders: Boolean = true,
    val intervalMinutes: Int = 5,
    val reminderText: String = REMINDER_TEXT,
    val initialHeadline: String = INITIAL_HEADLINE,
    val reminderHeadline: String = REMINDER_HEADLINE,
    val initialStyles: String = "",
    val reminderStyles: String = "",
) {
    init {
        require(countdownSeconds in COUNTDOWN_RANGE && intervalMinutes in INTERVAL_RANGE)
        require(initialText.isNotBlank() && reminderText.isNotBlank())
        require(initialHeadline.isNotBlank() && reminderHeadline.isNotBlank())
    }

    val initialBody get() = StyledBody(initialText, initialStyles)
    val reminderBody get() = StyledBody(reminderText, reminderStyles)
    fun message(app: String, reason: String) = reminderBody.substitute(app, reason).text

    companion object {
        val COUNTDOWN_RANGE = 0..120
        val INTERVAL_RANGE = 1..180
        const val INITIAL_TEXT = "Scrolling can take more time than you intend. Repeatedly shifting attention can make it harder to concentrate. An endless feed can invite compulsive checking, and what you see may affect your mood and well-being."
        const val REMINDER_TEXT = "Time can slip by when a feed keeps going. Are you still using [app] for your original reason?\n\n“[your choice]”"
        const val INITIAL_HEADLINE = "Pause before you scroll."
        const val REMINDER_HEADLINE = "Check your focus."
    }
}

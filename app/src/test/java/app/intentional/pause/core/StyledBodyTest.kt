package app.intentional.pause.core

import org.junit.Assert.assertEquals
import org.junit.Test

class StyledBodyTest {
    @Test fun overlappingFormatsSurviveEditsAndIndependentToggles() {
        val body = StyledBody("go now").toggle(StyledBody.BOLD, 0, 2).toggle(StyledBody.ITALIC, 1, 6)
        assertEquals("132222", body.styles)
        assertEquals("12222", body.edited("g now", 1, 0).styles)
        assertEquals("1572222", body.edited("goo now", 1, 5).toggle(StyledBody.UNDERLINE, 2, 3).styles)
        assertEquals("022222", body.toggle(StyledBody.BOLD, 0, 2).styles)
    }

    @Test fun placeholderExpansionPreservesFormattingAndLiteralUserInput() {
        val body = StyledBody("[app] / [your choice]").toggle(StyledBody.UNDERLINE, 8, 21)
        val shown = body.substitute("Reader", "[app]")
        assertEquals("Reader / [app]", shown.text)
        assertEquals("00000000044444", shown.styles)
    }
}

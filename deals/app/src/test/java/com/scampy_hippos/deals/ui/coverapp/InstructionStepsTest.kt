package com.scampy_hippos.deals.ui.coverapp

import org.junit.Assert.assertEquals
import org.junit.Test

class InstructionStepsTest {

    @Test
    fun splitsLinesAndDropsBlanks() {
        assertEquals(
            listOf("Preheat oven.", "Mix everything."),
            instructionSteps("Preheat oven.\r\n\r\n  Mix everything.  \r\n")
        )
    }

    @Test
    fun dropsStepHeadingLines() {
        assertEquals(
            listOf("Boil water.", "Add pasta."),
            instructionSteps("STEP 1\r\nBoil water.\r\nstep 2:\r\nAdd pasta.")
        )
    }

    @Test
    fun keepsLinesThatOnlyStartWithStep() {
        assertEquals(listOf("Step back and let it rest."), instructionSteps("Step back and let it rest."))
    }

    @Test
    fun emptyInstructionsGiveNoSteps() {
        assertEquals(emptyList<String>(), instructionSteps("  \r\n "))
    }
}

class CookingTimeTest {

    @Test
    fun addsUpMinutesAndHours() {
        assertEquals(95, estimatedCookingMinutes("Simmer for 1 hour. Bake for 35 minutes."))
    }

    @Test
    fun rangesCountTheLongerEnd() {
        assertEquals(10, estimatedCookingMinutes("Rest 5-10 mins."))
        assertEquals(120, estimatedCookingMinutes("Braise 1 to 2 hours."))
    }

    @Test
    fun noDurationsGiveNull() {
        assertEquals(null, estimatedCookingMinutes("Serve with 2 eggs at 180C."))
    }

    @Test
    fun formatsMinutesAndHours() {
        assertEquals("About 45 min", formatCookingTime(45))
        assertEquals("About 2 hr", formatCookingTime(120))
        assertEquals("About 1 hr 35 min", formatCookingTime(95))
    }
}

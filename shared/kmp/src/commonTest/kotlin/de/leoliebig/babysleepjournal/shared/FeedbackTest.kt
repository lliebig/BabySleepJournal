package de.leoliebig.babysleepjournal.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FeedbackTest {
    @Test
    fun vibrationOffGivesNoPattern() {
        assertNull(vibrationPatternFor(Feedback.WOKE_UP, FeedbackSettings(vibrationEnabled = false)))
    }

    @Test
    fun defaultIsLowIntensity() {
        assertEquals(0.3f, vibrationPatternFor(Feedback.WOKE_UP, FeedbackSettings())!!.strength)
    }
}

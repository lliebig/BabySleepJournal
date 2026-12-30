package de.leoliebig.babysleepjournal.shared

/** Which confirmation the platform should play after an action. */
enum class Feedback {
    NIGHT_STARTED,
    WOKE_UP,
    NIGHT_STOPPED,
    UNDONE,
    ERROR,
}

enum class VibrationIntensity {
    LOW,
    MEDIUM,
    HIGH;

    /** Relative strength from 0 to 1, for Core Haptics intensity or Android amplitude. */
    val strength: Float
        get() = when (this) {
            LOW -> 0.3f
            MEDIUM -> 0.6f
            HIGH -> 1.0f
        }
}

data class FeedbackSettings(
    val vibrationEnabled: Boolean = true,
    val intensity: VibrationIntensity = VibrationIntensity.LOW,
)

/**
 * A vibration as alternating on and off times in milliseconds, starting with "on".
 * Each action has its own pattern so it can be told apart without looking.
 */
data class VibrationPattern(val timingsMillis: List<Long>, val strength: Float)

fun vibrationPatternFor(feedback: Feedback, settings: FeedbackSettings): VibrationPattern? {
    if (!settings.vibrationEnabled) return null
    val timings = when (feedback) {
        Feedback.NIGHT_STARTED -> listOf(400L)
        Feedback.WOKE_UP -> listOf(60L, 120L, 60L)
        Feedback.NIGHT_STOPPED -> listOf(60L, 120L, 60L, 120L, 60L)
        Feedback.UNDONE -> listOf(40L)
        Feedback.ERROR -> listOf(250L, 150L, 250L)
    }
    return VibrationPattern(timings, settings.intensity.strength)
}

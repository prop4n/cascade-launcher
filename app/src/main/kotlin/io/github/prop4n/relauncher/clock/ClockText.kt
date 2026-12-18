package io.github.prop4n.relauncher.clock

/** How the digits are laid out: in a row, or hours above minutes in a column. */
enum class ClockLayout { ROW, COLUMN }

/**
 * A clock face: a typeface from the app's assets (cut down to digits) with the spacing it was
 * set at. [weights] is the range of its weight axis, if it has one, and [signature] the weight
 * it is shown at until the user changes it.
 */
enum class ClockStyle(
    val font: String? = null,
    val weights: IntRange? = null,
    val signature: Int = 400,
    /** Letter spacing, in ems. */
    val tracking: Float = 0f,
    /** Distance between two lines of a column, as a share of the size. */
    val leading: Float = 0.86f,
    /** Size against the others, so every face stands about as tall. */
    val scale: Float = 1f,
    /** Numerals around a dial with hands, instead of digits. */
    val analog: Boolean = false,
) {
    CLASSIC,
    BUBBLE("unbounded", 500..900, 900, tracking = -0.07f, leading = 0.74f),
    SOFT("fraunces", 300..900, 900, tracking = -0.05f, leading = 0.74f, scale = 1.05f),
    GROTESK("bricolage", 300..800, 800, tracking = -0.03f, leading = 0.78f, scale = 1.1f),
    EDITORIAL("instrumentserif", tracking = -0.02f, leading = 0.78f, scale = 1.2f),
    POSTER("bigshoulders", 300..900, 800, leading = 0.8f, scale = 1.2f),
    RETRO("shrikhand", tracking = -0.04f, leading = 0.78f),
    LINE("spacegrotesk", 300..700, 300, tracking = -0.02f, leading = 0.8f, scale = 1.05f),
    NUMERALS("bricolage", 300..800, 800, analog = true);

    /** A stored weight, kept inside what the face can do; its signature when there is none. */
    fun weightOf(stored: Int?): Int {
        val range = weights ?: return signature
        return stored?.coerceIn(range) ?: signature
    }
}

object ClockText {

    /**
     * The lines the clock shows. In 24-hour time the hour keeps its leading zero, as clocks do;
     * in 12-hour time it does not. In a column, hours and minutes each get a line.
     */
    fun lines(hour24: Int, minute: Int, is24Hour: Boolean, layout: ClockLayout): List<String> {
        val hour = if (is24Hour) "%02d".format(hour24) else hour12(hour24).toString()
        val minutes = "%02d".format(minute)
        return when (layout) {
            ClockLayout.ROW -> listOf("$hour:$minutes")
            ClockLayout.COLUMN -> listOf(hour, minutes)
        }
    }

    fun hour12(hour24: Int): Int = if (hour24 % 12 == 0) 12 else hour24 % 12

    /** Angles of the hands in degrees, clockwise from twelve: the hour hand creeps with the minutes. */
    fun handAngles(hour24: Int, minute: Int): Pair<Float, Float> =
        ((hour24 % 12) * 30f + minute * 0.5f) to minute * 6f
}

package studio.sniffa.hideandseek.client.math

object Easing {

    fun smooth(value: Double): Double = value * value * (3.0 - 2.0 * value)

    fun smooth(value: Float): Float = value * value * (3f - 2f * value)

    fun cubic(value: Double): Double =
        if (value < 0.5) 4.0 * value * value * value else 1.0 - Math.pow(-2.0 * value + 2.0, 3.0) / 2.0

    fun wrap(degrees: Double): Double = ((degrees % 360.0) + 540.0) % 360.0 - 180.0

    fun ease(dt: Double, rate: Double): Double = 1.0 - Math.exp(-dt * rate)
}

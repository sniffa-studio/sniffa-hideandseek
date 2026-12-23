package studio.sniffa.hideandseek.client.winter.post

import studio.sniffa.hideandseek.client.cinema.Cinema

object CinemaFocus {

    private const val FOCUS_FADE_MILLIS = 700f

    private var focus = 0f
    private var focusAt = 0L

    fun amount(): Float {
        val now = System.currentTimeMillis()
        val elapsed = (now - focusAt).coerceAtLeast(0L).toFloat()
        focusAt = now
        val target = if (Cinema.blurs()) 1f else 0f
        val step = elapsed / FOCUS_FADE_MILLIS
        focus = if (target > focus) minOf(target, focus + step) else maxOf(target, focus - step)
        return focus
    }
}

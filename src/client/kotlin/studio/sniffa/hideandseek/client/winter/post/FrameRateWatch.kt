package studio.sniffa.hideandseek.client.winter.post

import net.minecraft.client.Minecraft

object FrameRateWatch {

    private const val SLOW_FPS = 40.0
    private const val VERY_SLOW_FPS = 26.0
    private const val SLOW_SECONDS = 6.0
    private const val CAP_SHARE = 0.65

    private var lastFrame = 0L
    private var averageFrame = 1.0 / 60.0
    private var slowFor = 0.0

    fun tooSlow(quality: WinterPost.Quality): Boolean {
        val now = System.nanoTime()
        val last = lastFrame
        lastFrame = now
        if (last == 0L) return false
        val seconds = ((now - last) / 1.0e9).coerceIn(0.0, 0.5)
        averageFrame += (seconds - averageFrame) * 0.05
        val fps = 1.0 / averageFrame
        val cap = Minecraft.getInstance().framerateLimitTracker.framerateLimit
        val limit = minOf(if (quality == WinterPost.Quality.HIGH) SLOW_FPS else VERY_SLOW_FPS, cap * CAP_SHARE)
        slowFor = if (fps < limit) slowFor + seconds else 0.0
        if (slowFor < SLOW_SECONDS) return false
        slowFor = 0.0
        return true
    }
}

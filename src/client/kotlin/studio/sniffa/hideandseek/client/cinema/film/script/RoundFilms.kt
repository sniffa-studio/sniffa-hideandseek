package studio.sniffa.hideandseek.client.cinema.film.script

import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import studio.sniffa.hideandseek.client.cinema.IntroMusic
import studio.sniffa.hideandseek.client.cinema.PedestalFrames
import studio.sniffa.hideandseek.client.cinema.film.Caption
import studio.sniffa.hideandseek.client.cinema.film.Film
import studio.sniffa.hideandseek.client.cinema.film.Key
import studio.sniffa.hideandseek.client.cinema.film.Shot
import studio.sniffa.hideandseek.client.cinema.stage.Stage
import studio.sniffa.hideandseek.client.ui.text.ShineText
import studio.sniffa.hideandseek.net.payload.cinema.film.IntroPayload
import studio.sniffa.hideandseek.net.payload.round.MomentPayload

object RoundFilms {

    const val ROUND_OPENS = "ʀᴜɴᴅᴇ ʙᴇɢɪɴɴᴛ"
    private const val SEEKS = "ꜱᴜᴄʜᴛ ᴇᴜᴄʜ"
    private const val SEEKER_ABOVE = "ᴅᴇʀ ꜱᴜᴄʜᴇʀ"
    private const val SEEKER_RED = 0xFFE8394A.toInt()
    private const val TICK_MILLIS = 50L
    private const val BAR_SHARE = 0.12f
    private const val MOMENT_BAR_SHARE = 0.08f
    private const val SEEKER_BACK = 4.6
    private const val SEEKER_UP = 0.85
    private const val SEEKER_CLOSE_BACK = 2.9
    private const val SEEKER_LOOK_UP = 1.65
    private const val INTRO_END_EARLY_MILLIS = 200L
    private const val REVEAL_MILLIS = 3500L
    private val SEEKER_LIGHT = Vector3f(1f, 0.42f, 0.36f)
    private const val SEEKER_BRIGHTNESS = 1.1f
    private const val REVEAL_PUSH_MILLIS = 2400L
    private const val REVEAL_LOW = 0.5
    private const val REVEAL_WIDE_BACK = 13.0
    private const val OPENING_HOLD_MILLIS = 1500L
    private const val SCENE_REVEAL_AT = 1400L
    private const val SCENE_BARS_MILLIS = 600_000L

    fun intro(payload: IntroPayload): Film {
        if (payload.seeker.isEmpty()) {
            return opening(payload)
        }
        val spot = Vec3(payload.x, payload.y, payload.z)
        val facing = Facing.of(payload.yaw)
        val length = payload.lengthTicks * TICK_MILLIS - INTRO_END_EARLY_MILLIS
        val reveal = (payload.lengthTicks * TICK_MILLIS - REVEAL_MILLIS).coerceAtLeast(0L)
        val look = spot.add(0.0, SEEKER_LOOK_UP, 0.0)

        val wide = Shot(CameraHandoff.take() ?: spot.add(facing.scale(REVEAL_WIDE_BACK)).add(0.0, REVEAL_LOW, 0.0), look)
        val medium = Shot(spot.add(facing.scale(SEEKER_BACK + 1.4)).add(0.0, REVEAL_LOW, 0.0), look)
        val close = Shot(spot.add(facing.scale(SEEKER_CLOSE_BACK + 0.4)).add(0.0, SEEKER_UP + 0.3, 0.0), look)

        val keys = mutableListOf(
            Key(0L, wide),
            Key(reveal.coerceAtLeast(1L), medium),
            Key(reveal + REVEAL_PUSH_MILLIS, close),
            Key(maxOf(reveal + REVEAL_PUSH_MILLIS + 1, length), close),
        )
        val captions = listOf(Caption(reveal, payload.seeker, SEEKS, SEEKER_RED, ShineText.Style.RED))
        val film = Film(System.currentTimeMillis(), keys, captions, ROUND_OPENS, keys.last().at, true, BAR_SHARE, blur = false, flashAt = reveal)
        Stage.begin(listOf(spot), listOf(payload.yaw), longArrayOf(reveal), keys.last().at, spot, facing, -1L,
            gifts = false, tint = SEEKER_LIGHT, brightness = SEEKER_BRIGHTNESS, sweep = false, confetti = false)
        IntroMusic.land(reveal, keys.last().at)
        PedestalFrames.begin(listOf(PedestalFrames.Frame(spot, PedestalFrames.SEEKER_RED, reveal)), keys.last().at)
        return film
    }

    private fun opening(payload: IntroPayload): Film {
        val length = payload.lengthTicks * TICK_MILLIS
        val held = length + OPENING_HOLD_MILLIS
        val film = Film(System.currentTimeMillis(), listOf(Key(0L, null), Key(held, null)), emptyList(), "", held, false, 0f,
            cardMillis = length, blur = false)
        IntroMusic.play()
        return film
    }

    fun sceneBars(): Film =
        Film(System.currentTimeMillis(), listOf(Key(0L, null), Key(SCENE_BARS_MILLIS, null)), emptyList(), "",
            SCENE_BARS_MILLIS, false, BAR_SHARE, blur = false, scene = true)

    fun sceneReveal(spot: Vec3, yaw: Float, seeker: String, millis: Long): Film {
        val keys = listOf(Key(0L, null), Key(millis, null))
        val captions = listOf(Caption(SCENE_REVEAL_AT, seeker, SEEKS, SEEKER_RED, ShineText.Style.RED, above = SEEKER_ABOVE))
        val film = Film(System.currentTimeMillis(), keys, captions, ROUND_OPENS, millis, false, BAR_SHARE, blur = false, flashAt = SCENE_REVEAL_AT, scene = true)
        Stage.begin(listOf(spot), listOf(yaw), longArrayOf(SCENE_REVEAL_AT), millis, spot, Facing.of(yaw), -1L,
            gifts = false, tint = SEEKER_LIGHT, brightness = SEEKER_BRIGHTNESS, sweep = false, confetti = false)
        PedestalFrames.begin(listOf(PedestalFrames.Frame(spot, PedestalFrames.SEEKER_RED, SCENE_REVEAL_AT)), millis)
        return film
    }

    fun moment(payload: MomentPayload): Film {
        val length = payload.millis.toLong().coerceAtLeast(1L)
        return Film(
            System.currentTimeMillis(),
            listOf(Key(0L, null), Key(length, null)),
            listOf(Caption(0L, payload.name, payload.detail, payload.colour)),
            "",
            length,
            false,
            MOMENT_BAR_SHARE,
        )
    }
}

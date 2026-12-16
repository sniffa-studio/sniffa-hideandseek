package studio.sniffa.client.cinema

import studio.sniffa.client.ui.text.ShineText
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.phys.Vec3
import studio.sniffa.client.ui.hud.Vignette
import studio.sniffa.client.ui.theme.Palette
import studio.sniffa.net.payload.cinema.CameraPayload
import studio.sniffa.net.payload.cinema.CeremonyPayload
import studio.sniffa.net.payload.cinema.CinemaPayload
import studio.sniffa.net.payload.cinema.IntroPayload
import studio.sniffa.net.payload.round.MomentPayload
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Cinema {

    private const val STEP_SPACING = 1.75
    private val HEIGHTS = doubleArrayOf(1.598, 1.148, 0.798)
    private val PLACE_COLOURS = intArrayOf(0xFFF2C65A.toInt(), 0xFFDDE6EF.toInt(), 0xFFD9884A.toInt())
    private const val SEEKER_RED = 0xFFE8394A.toInt()

    private const val TICK_MILLIS = 50L
    private const val LIFT_MILLIS = 1500L
    private const val LEAVE_BEFORE_REVEAL_MILLIS = 350L
    private const val ARRIVE_AFTER_REVEAL_MILLIS = 650L
    private const val HOLD_WINNER_MILLIS = 2600L
    private const val PULL_BACK_MILLIS = 1200L
    private const val RETURN_MILLIS = 1500L
    private const val BARS_MILLIS = 600f

    private const val BAR_SHARE = 0.12f
    private const val MOMENT_BAR_SHARE = 0.08f
    private const val CAPTION_SCALE = 2f
    private const val CAPTION_FADE_MILLIS = 300f
    private const val CEREMONY_BAR_SHARE = 0.13f
    private const val ROUND_OPENS = "ʀᴜɴᴅᴇ ʙᴇɢɪɴɴᴛ"
    private const val SEEKS = "ꜱᴜᴄʜᴛ ᴇᴜᴄʜ"

    private const val WIDE_BACK = 10.5
    private const val WIDE_UP = 3.2
    private const val WIDE_LOOK_UP = 2.7
    private const val CLOSE_BACK = 3.4
    private const val CLOSE_UP = 1.8
    private const val CLOSE_LOOK_UP = 1.4

    private const val ORBIT_STEP_MILLIS = 100L
    private const val SEEKER_BACK = 4.6
    private const val SEEKER_UP = 0.85
    private const val SEEKER_CLOSE_BACK = 2.9
    private const val SEEKER_CLOSE_UP = 1.05
    private const val SEEKER_LOOK_UP = 1.65
    private const val EYE_HEIGHT = 1.62
    private const val CAMERA_START_FRESH_MILLIS = 2000L
    private const val INTRO_END_EARLY_MILLIS = 200L

    private const val STAGE_WIDE_BACK = 12.0
    private const val STAGE_WIDE_UP = 3.4
    private const val STAGE_WIDE_LOOK_UP = 1.8
    private const val STAGE_MEDIUM_BACK = 6.5
    private const val STAGE_MEDIUM_UP = 2.4
    private const val STAGE_CLOSE_BACK = 3.3
    private const val STAGE_CLOSE_UP = 1.75
    private const val STAGE_LOOK_UP = 1.35
    private const val STAGE_DRUM_MILLIS = 1800L
    private const val STAGE_ARRIVE_EARLY_MILLIS = 150L
    private const val STAGE_PUSH_IN_MILLIS = 900L
    private const val STAGE_WINNER_MILLIS = 4000L
    private const val CAPTION_PADDING = 6f
    private const val REVEAL_MILLIS = 3500L
    private val SEEKER_LIGHT = org.joml.Vector3f(1f, 0.42f, 0.36f)
    private const val SEEKER_BRIGHTNESS = 1.1f
    private const val REVEAL_PUSH_MILLIS = 2400L
    private const val REVEAL_LOW = 0.5
    private const val REVEAL_WIDE_BACK = 13.0
    private const val OPENING_CARD_FADE_MILLIS = 700f
    private const val OPENING_HOLD_MILLIS = 1500L
    private const val FLASH_DIM = 0.6f
    private const val FLASH_DIM_IN_MILLIS = 600f
    private const val FLASH_MILLIS = 450f
    private const val FLASH_PEAK = 0.85f
    private const val CARD_TITLE = "ʜɪᴅᴇ & ꜱᴇᴇᴋ"
    private const val CARD_LINE = "ᴡᴇɪʜɴᴀᴄʜᴛᴇɴ"
    private const val CARD_SCALE = 4f

    private const val BLACK = 0xFF050608.toInt()
    private const val PLACE_GREY = 0xFF9AA4AE.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    private class Shot(val eye: Vec3, val look: Vec3)

    private class CameraStart(val eye: Vec3, val at: Long)

    private var cameraStart: CameraStart? = null

    private fun takeCameraStart(): Vec3? {
        val start = cameraStart ?: return null
        cameraStart = null
        return if (System.currentTimeMillis() - start.at <= CAMERA_START_FRESH_MILLIS) start.eye else null
    }

    private class Key(val at: Long, val shot: Shot?, val linear: Boolean = false)

    private class Caption(
        val at: Long,
        val name: String,
        val detail: String,
        val colour: Int,
        val shine: ShineText.Style? = null,
        val above: String = "",
        val detailColour: Int = Palette.TEXT,
    )

    private class Film(
        val startedAt: Long,
        val keys: List<Key>,
        val captions: List<Caption>,
        val title: String,
        val length: Long,
        val moves: Boolean,
        val barShare: Float,
        val cardMillis: Long = 0L,
        val blur: Boolean = true,
        val flashAt: Long = -1L,
    )

    @Volatile
    private var film: Film? = null

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(CinemaPayload.TYPE) { payload, _ -> ceremony(payload) }
        ClientPlayNetworking.registerGlobalReceiver(CeremonyPayload.TYPE) { payload, _ -> ceremony(payload) }
        ClientPlayNetworking.registerGlobalReceiver(IntroPayload.TYPE) { payload, _ -> intro(payload) }
        ClientPlayNetworking.registerGlobalReceiver(CameraPayload.TYPE) { payload, _ -> cameraStart = CameraStart(Vec3(payload.x, payload.y + EYE_HEIGHT, payload.z), System.currentTimeMillis()) }
        ClientPlayNetworking.registerGlobalReceiver(MomentPayload.TYPE) { payload, _ -> moment(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> film = null }
        Stage.install()
        IntroMusic.install()
        PedestalFrames.install()
    }

    private fun ceremony(payload: CeremonyPayload) {
        val places = payload.places
        if (places.isEmpty()) {
            film = null
            Stage.stop()
            PedestalFrames.stop()
            return
        }

        val spots = places.map { Vec3(it.x, it.y, it.z) }
        val centre = spots.fold(Vec3.ZERO) { sum, spot -> sum.add(spot) }.scale(1.0 / spots.size)
        val facing = meanFacing(places.map { it.yaw })
        var spread = 0.0
        for (a in spots) for (b in spots) spread = maxOf(spread, a.distanceTo(b))

        val back = maxOf(STAGE_WIDE_BACK, spread * 1.5 + 4.0)
        val wide = Shot(
            takeCameraStart() ?: centre.add(facing.scale(back)).add(0.0, STAGE_WIDE_UP + spread * 0.12, 0.0),
            centre.add(0.0, STAGE_WIDE_LOOK_UP, 0.0),
        )
        fun medium(place: Int): Shot {
            val spot = spots[place]
            val toward = facing(places[place].yaw)
            return Shot(spot.add(toward.scale(STAGE_MEDIUM_BACK)).add(0.0, STAGE_MEDIUM_UP, 0.0), spot.add(0.0, STAGE_LOOK_UP, 0.0))
        }
        fun close(place: Int): Shot {
            val spot = spots[place]
            val toward = facing(places[place].yaw)
            return Shot(spot.add(toward.scale(STAGE_CLOSE_BACK)).add(0.0, STAGE_CLOSE_UP, 0.0), spot.add(0.0, STAGE_LOOK_UP, 0.0))
        }

        val count = places.size
        val first = payload.untilFirstTicks * TICK_MILLIS
        val gap = payload.gapTicks * TICK_MILLIS
        val reveals = LongArray(count) { place -> first + (count - 1 - place) * gap }

        val keys = mutableListOf(Key(0L, null), Key(LIFT_MILLIS, wide))
        val captions = mutableListOf<Caption>()
        var shot = wide
        for (order in 0 until count) {
            val place = count - 1 - order
            val reveal = reveals[place]
            val drum = maxOf(keys.last().at + 1, reveal - STAGE_DRUM_MILLIS)
            keys += Key(drum, shot)
            keys += Key(maxOf(drum + 1, reveal - STAGE_ARRIVE_EARLY_MILLIS), medium(place))
            shot = close(place)
            keys += Key(maxOf(keys.last().at + 1, reveal + STAGE_PUSH_IN_MILLIS), shot)
            captions += Caption(reveal, places[place].name, places[place].detail, WHITE,
                shine = if (place == 0) ShineText.Style.WINNER else null,
                above = "ᴘʟᴀᴛᴢ ${place + 1}", detailColour = PLACE_COLOURS[0])
        }

        keys += Key(reveals[0] + STAGE_WINNER_MILLIS, shot)

        val length = keys.last().at
        film = Film(System.currentTimeMillis(), keys, captions, "", length, true, CEREMONY_BAR_SHARE, blur = false)
        Stage.begin(spots, places.map { it.yaw }, reveals, length, centre, facing, reveals[0] + STAGE_PUSH_IN_MILLIS)
        PedestalFrames.begin(spots.indices.map { place ->
            PedestalFrames.Frame(spots[place], PedestalFrames.PLACE_TINTS[place.coerceAtMost(PedestalFrames.PLACE_TINTS.size - 1)], reveals[place])
        }, length)
    }

    private fun meanFacing(yaws: List<Float>): Vec3 {
        var x = 0.0
        var z = 0.0
        for (yaw in yaws) {
            val direction = facing(yaw)
            x += direction.x
            z += direction.z
        }
        val length = sqrt(x * x + z * z)
        return if (length < 1.0e-6) facing(yaws.first()) else Vec3(x / length, 0.0, z / length)
    }

    private fun ceremony(payload: CinemaPayload) {
        val count = payload.names.size
        if (count == 0) {
            film = null
            return
        }

        val origin = Vec3(payload.x, payload.y, payload.z)
        val facing = facing(payload.yaw)
        val side = Vec3(-facing.z, 0.0, facing.x)

        fun step(place: Int): Vec3 = when (place) {
            0 -> origin
            1 -> origin.add(side.scale(STEP_SPACING))
            else -> origin.subtract(side.scale(STEP_SPACING))
        }

        val wide = Shot(origin.add(facing.scale(WIDE_BACK)).add(0.0, WIDE_UP, 0.0), origin.add(0.0, WIDE_LOOK_UP, 0.0))
        fun close(place: Int): Shot {
            val height = HEIGHTS[place]
            return Shot(
                step(place).add(facing.scale(CLOSE_BACK)).add(0.0, height + CLOSE_UP, 0.0),
                step(place).add(0.0, height + CLOSE_LOOK_UP, 0.0),
            )
        }

        val first = payload.untilFirstTicks * TICK_MILLIS
        val gap = payload.gapTicks * TICK_MILLIS

        val keys = mutableListOf(Key(0L, null), Key(LIFT_MILLIS, wide))
        val captions = mutableListOf<Caption>()
        var shot = wide
        for (order in 0 until count) {
            val place = count - 1 - order
            val reveal = first + order * gap
            val leave = maxOf(keys.last().at, reveal - LEAVE_BEFORE_REVEAL_MILLIS)
            keys += Key(leave, shot)
            shot = close(place)
            keys += Key(maxOf(leave + 1, reveal + ARRIVE_AFTER_REVEAL_MILLIS), shot)
            captions += Caption(reveal, payload.names[place], payload.details.getOrElse(place) { "" }, WHITE,
                above = "ᴘʟᴀᴛᴢ ${place + 1}", detailColour = PLACE_COLOURS[0])
        }
        val held = keys.last().at + HOLD_WINNER_MILLIS
        keys += Key(held, shot)
        keys += Key(held + PULL_BACK_MILLIS, wide)
        keys += Key(held + PULL_BACK_MILLIS + RETURN_MILLIS, null)

        film = Film(System.currentTimeMillis(), keys, captions, "", keys.last().at, true, CEREMONY_BAR_SHARE, blur = false)
    }

    private fun intro(payload: IntroPayload) {
        if (payload.seeker.isEmpty()) {
            opening(payload)
            return
        }
        val spot = Vec3(payload.x, payload.y, payload.z)
        val facing = facing(payload.yaw)
        val length = payload.lengthTicks * TICK_MILLIS - INTRO_END_EARLY_MILLIS
        val reveal = (payload.lengthTicks * TICK_MILLIS - REVEAL_MILLIS).coerceAtLeast(0L)
        val look = spot.add(0.0, SEEKER_LOOK_UP, 0.0)

        val wide = Shot(takeCameraStart() ?: spot.add(facing.scale(REVEAL_WIDE_BACK)).add(0.0, REVEAL_LOW, 0.0), look)
        val medium = Shot(spot.add(facing.scale(SEEKER_BACK + 1.4)).add(0.0, REVEAL_LOW, 0.0), look)
        val close = Shot(spot.add(facing.scale(SEEKER_CLOSE_BACK + 0.4)).add(0.0, SEEKER_UP + 0.3, 0.0), look)

        val keys = mutableListOf(
            Key(0L, wide),
            Key(reveal.coerceAtLeast(1L), medium),
            Key(reveal + REVEAL_PUSH_MILLIS, close),
            Key(maxOf(reveal + REVEAL_PUSH_MILLIS + 1, length), close),
        )
        val captions = listOf(Caption(reveal, payload.seeker, SEEKS, SEEKER_RED, ShineText.Style.RED))
        film = Film(System.currentTimeMillis(), keys, captions, ROUND_OPENS, keys.last().at, true, BAR_SHARE, blur = false, flashAt = reveal)
        Stage.begin(listOf(spot), listOf(payload.yaw), longArrayOf(reveal), keys.last().at, spot, facing, -1L,
            gifts = false, tint = SEEKER_LIGHT, brightness = SEEKER_BRIGHTNESS, sweep = false, confetti = false)
        IntroMusic.land(reveal, keys.last().at)
        PedestalFrames.begin(listOf(PedestalFrames.Frame(spot, PedestalFrames.SEEKER_RED, reveal)), keys.last().at)
    }

    private fun opening(payload: IntroPayload) {
        val length = payload.lengthTicks * TICK_MILLIS
        val held = length + OPENING_HOLD_MILLIS
        film = Film(System.currentTimeMillis(), listOf(Key(0L, null), Key(held, null)), emptyList(), "", held, false, 0f,
            cardMillis = length, blur = false)
        IntroMusic.play()
    }

    private fun moment(payload: MomentPayload) {
        val current = running()
        if (current != null && current.moves) {
            return
        }
        val length = payload.millis.toLong().coerceAtLeast(1L)
        film = Film(
            System.currentTimeMillis(),
            listOf(Key(0L, null), Key(length, null)),
            listOf(Caption(0L, payload.name, payload.detail, payload.colour)),
            "",
            length,
            false,
            MOMENT_BAR_SHARE,
        )
    }

    private fun running(): Film? {
        val playing = film ?: return null
        if (System.currentTimeMillis() - playing.startedAt > playing.length) {
            film = null
            return null
        }
        return playing
    }

    @JvmStatic
    fun showing(): Boolean = running() != null

    @JvmStatic
    fun takesOver(): Boolean = running()?.moves == true

    @JvmStatic
    fun blurs(): Boolean = running()?.let { it.moves && it.blur } == true

    @JvmStatic
    fun frame(homeX: Double, homeY: Double, homeZ: Double, homeYaw: Float, homePitch: Float): DoubleArray? {
        val playing = running() ?: return null
        if (!playing.moves) {
            return null
        }
        val now = System.currentTimeMillis() - playing.startedAt

        val home = Vec3(homeX, homeY, homeZ)
        val homeShot = Shot(home, home.add(Vec3.directionFromRotation(homePitch, homeYaw)))

        val keys = playing.keys
        var index = 0
        while (index < keys.size - 2 && keys[index + 1].at <= now) {
            index++
        }
        val from = keys[index]
        val to = keys[index + 1]
        val span = (to.at - from.at).coerceAtLeast(1L).toDouble()
        val raw = ((now - from.at) / span).coerceIn(0.0, 1.0)
        val progress = if (to.linear) raw else smooth(raw)

        val a = from.shot ?: homeShot
        val b = to.shot ?: homeShot
        val eye = a.eye.lerp(b.eye, progress)
        val look = a.look.lerp(b.look, progress).subtract(eye)

        val flat = sqrt(look.x * look.x + look.z * look.z)
        val yaw = Math.toDegrees(atan2(-look.x, look.z))
        val pitch = -Math.toDegrees(atan2(look.y, flat))
        return doubleArrayOf(eye.x, eye.y, eye.z, yaw, pitch)
    }

    @JvmStatic
    fun drawBars(graphics: GuiGraphicsExtractor) {
        val playing = running() ?: return
        val now = System.currentTimeMillis() - playing.startedAt
        drawCard(graphics, playing, now)
        val opening = (now / BARS_MILLIS).coerceIn(0f, 1f)
        val closing = ((playing.length - now) / BARS_MILLIS).coerceIn(0f, 1f)
        val amount = smoothF(minOf(opening, closing))

        val width = graphics.guiWidth()
        val height = graphics.guiHeight()
        val font = Minecraft.getInstance().font
        val needed = playing.captions.maxOfOrNull { captionHeight(it, if (playing.moves) CAPTION_SCALE else 1f, font.lineHeight.toFloat()) } ?: 0f
        val bar = (height * playing.barShare * amount).toInt()
        val bottom = (maxOf(height * playing.barShare, needed + CAPTION_PADDING * 2f) * amount).toInt()
        if (bar <= 0) {
            return
        }

        graphics.fill(0, 0, width, bar, BLACK)
        graphics.fill(0, height - bottom, width, height, BLACK)

        if (playing.title.isNotEmpty()) {
            if (playing.title == ROUND_OPENS) {
                ShineText.drawCentred(graphics, font, playing.title, width / 2f, (bar - font.lineHeight) / 2f,
                    ShineText.Style.XMAS, amount, now, stagger = true, bounce = true)
            } else {
                graphics.text(font, playing.title, (width - font.width(playing.title)) / 2, (bar - font.lineHeight) / 2,
                    Vignette.alpha(Palette.GOLD, amount), false)
            }
        }

        val caption = playing.captions.lastOrNull { it.at <= now } ?: return
        val shown = ((now - caption.at) / CAPTION_FADE_MILLIS).coerceIn(0f, 1f) * amount
        val scale = if (playing.moves) CAPTION_SCALE else 1f
        val centreY = height - bottom / 2f

        val since = now - caption.at
        if (caption.above.isNotEmpty()) {
            val line = font.lineHeight.toFloat()
            val nameHeight = line * scale
            val total = line + 2f + nameHeight + 2f + (if (caption.detail.isEmpty()) 0f else line)
            var y = centreY - total / 2f
            drawScaled(graphics, caption.above, y + line / 2f, 1f, Vignette.alpha(PLACE_GREY, shown))
            y += line + 2f
            drawScaled(graphics, caption.name, y + nameHeight / 2f, scale, Vignette.alpha(caption.colour, shown), caption.shine, shown, since)
            y += nameHeight + 2f
            if (caption.detail.isNotEmpty()) {
                drawScaled(graphics, caption.detail, y + line / 2f, 1f, Vignette.alpha(caption.detailColour, shown))
            }
            return
        }
        if (caption.detail.isEmpty()) {
            drawScaled(graphics, caption.name, centreY, scale, Vignette.alpha(caption.colour, shown), caption.shine, shown, since)
            return
        }
        drawScaled(graphics, caption.name, centreY - font.lineHeight * 0.45f * scale, scale, Vignette.alpha(caption.colour, shown),
            caption.shine, shown, since)
        drawScaled(graphics, caption.detail, centreY + font.lineHeight * 0.55f * scale, 1f, Vignette.alpha(Palette.TEXT, shown))
    }



    private fun drawCard(graphics: GuiGraphicsExtractor, playing: Film, now: Long) {
        val width = graphics.guiWidth()
        val height = graphics.guiHeight()
        if (playing.flashAt >= 0L) {
            if (now < playing.flashAt) {
                val dim = FLASH_DIM + (1f - FLASH_DIM) * (1f - smoothF((now / FLASH_DIM_IN_MILLIS).coerceIn(0f, 1f)))
                graphics.fill(0, 0, width, height, Vignette.alpha(BLACK, dim))
            } else {
                val after = (now - playing.flashAt) / FLASH_MILLIS
                if (after < 1f) graphics.fill(0, 0, width, height, Vignette.alpha(WHITE, (1f - after) * FLASH_PEAK))
            }
        }
        if (playing.cardMillis <= 0L) return
        val backdrop = ((playing.length - now) / OPENING_CARD_FADE_MILLIS).coerceIn(0f, 1f)
        graphics.fill(0, 0, width, height, Vignette.alpha(BLACK, smoothF(backdrop)))
        if (now >= playing.cardMillis) return
        val shown = ((playing.cardMillis - now) / OPENING_CARD_FADE_MILLIS).coerceIn(0f, 1f)
        val font = Minecraft.getInstance().font
        val textIn = (now / OPENING_CARD_FADE_MILLIS).coerceIn(0f, 1f) * shown
        graphics.pose().pushMatrix()
        graphics.pose().translate(width / 2f, height / 2f - font.lineHeight * CARD_SCALE * 0.6f)
        graphics.pose().scale(CARD_SCALE, CARD_SCALE)
        ShineText.drawCentred(graphics, font, CARD_TITLE, 0f, -font.lineHeight / 2f, ShineText.Style.XMAS, textIn, now, stagger = true, bounce = true)
        graphics.pose().popMatrix()
        drawScaled(graphics, CARD_LINE, height / 2f + font.lineHeight * 1.6f, 1.5f, Vignette.alpha(Palette.GOLD, textIn))
    }

    private fun captionHeight(caption: Caption, scale: Float, line: Float): Float {
        val name = line * scale
        val detail = if (caption.detail.isEmpty()) 0f else line + 2f
        val above = if (caption.above.isEmpty()) 0f else line + 2f
        return above + name + detail
    }

    private fun drawScaled(
        graphics: GuiGraphicsExtractor,
        text: String,
        centreY: Float,
        scale: Float,
        colour: Int,
        shine: ShineText.Style? = null,
        alpha: Float = 1f,
        since: Long = 0L,
    ) {
        val font = Minecraft.getInstance().font
        graphics.pose().pushMatrix()
        graphics.pose().translate(graphics.guiWidth() / 2f, centreY)
        graphics.pose().scale(scale, scale)
        if (shine != null) {
            ShineText.drawCentred(graphics, font, text, 0f, -font.lineHeight / 2f, shine, alpha, since)
        } else {
            graphics.text(font, text, -font.width(text) / 2, -font.lineHeight / 2, colour, true)
        }
        graphics.pose().popMatrix()
    }

    private fun facing(yawDegrees: Float): Vec3 {
        val yaw = Math.toRadians(yawDegrees.toDouble())
        return Vec3(-sin(yaw), 0.0, cos(yaw))
    }

    private fun smooth(value: Double): Double = value * value * (3.0 - 2.0 * value)

    private fun smoothF(value: Float): Float = value * value * (3f - 2f * value)
}

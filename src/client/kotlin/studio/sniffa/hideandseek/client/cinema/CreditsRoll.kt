package studio.sniffa.hideandseek.client.cinema

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.core.Holder
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleGround
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSky
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSnow
import studio.sniffa.hideandseek.net.payload.cinema.CreditsPayload
import kotlin.math.pow
import kotlin.math.sin

object CreditsRoll {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(CreditsPayload.TYPE) { payload, _ ->
            if (payload.entries.isNotEmpty()) {
                Minecraft.getInstance().gui.setScreen(CreditsScreen(payload.entries))
            }
        }
    }
}

class CreditsScreen(private val entries: List<CreditsPayload.Entry>) : Screen(Component.literal("Abspann")) {

    private class Note(val tick: Int, val sound: Holder<SoundEvent>, val semitone: Int, val volume: Float)

    private val openedAt = System.currentTimeMillis()
    private var ticks = 0
    private var hidHud = false

    override fun init() {
        val hud = Minecraft.getInstance().gui.hud
        if (!hidHud && !hud.isHidden) {
            hud.toggle()
            hidHud = true
        }
    }

    override fun removed() {
        val hud = Minecraft.getInstance().gui.hud
        if (hidHud && hud.isHidden) {
            hud.toggle()
        }
        hidHud = false
    }

    override fun isPauseScreen(): Boolean = false

    override fun tick() {
        music(ticks)
        ticks++
        if (seconds() > lengthSeconds()) {
            onClose()
        }
    }

    private fun seconds(): Float = (System.currentTimeMillis() - openedAt) / 1000f

    private fun isGroup(entry: CreditsPayload.Entry): Boolean = entry.roles == listOf(GROUP_MARK)

    private fun rowHeight(entry: CreditsPayload.Entry): Int = if (isGroup(entry)) GROUP_HEIGHT else ENTRY_HEIGHT

    private fun roles(entry: CreditsPayload.Entry): String =
        entry.roles.flatMap { it.split(',') }.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("  ·  ")

    private fun contentHeight(): Int = HEADER_HEIGHT + entries.sumOf { rowHeight(it) } + OUTRO_GAP + OUTRO_HEIGHT

    private fun stopScroll(): Float = height / 2f + contentHeight() - OUTRO_HEIGHT / 2f + GROUND_RISE

    private fun lengthSeconds(): Float = BLACK_FADE_SECONDS + stopScroll() / SPEED + HOLD_SECONDS + FADE_OUT_SECONDS

    private fun music(tick: Int) {
        val at = tick - MUSIC_DELAY_TICKS
        if (at < 0) return
        val fade = (1f - ((seconds() - (lengthSeconds() - FADE_OUT_SECONDS)) / FADE_OUT_SECONDS)).coerceIn(0f, 1f)
        val sounds = Minecraft.getInstance().soundManager
        val inLoop = at % LOOP_TICKS
        for (note in SONG) {
            if (note.tick == inLoop) {
                sounds.play(SimpleSoundInstance.forUI(note.sound.value(), 2.0.pow(note.semitone / 12.0).toFloat(), note.volume * fade))
            }
        }
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val now = System.currentTimeMillis()
        graphics.fillGradient(0, 0, width, height, NIGHT_TOP, NIGHT_LOW)
        TitleSky.stars(graphics, width, height, now)
        moon(graphics)
        TitleSnow.fall(graphics, width, height, now, TitleSnow.FAR)
        TitleSnow.fall(graphics, width, height, now, TitleSnow.MID)
        TitleGround.draw(graphics, width, height)
        garland(graphics, now)
        TitleSnow.fall(graphics, width, height, now, TitleSnow.NEAR)
        graphics.fill(0, 0, width, height, Vignette.alpha(BLACK, 1f - blackness()))
    }

    private fun moon(graphics: GuiGraphicsExtractor) {
        val x = width - MOON_EDGE - MOON_R
        val y = MOON_EDGE + MOON_R + GARLAND_DROP
        for (dy in -MOON_R - 3..MOON_R + 3) {
            for (dx in -MOON_R - 3..MOON_R + 3) {
                val d = kotlin.math.sqrt((dx * dx + dy * dy).toFloat())
                when {
                    d <= MOON_R -> graphics.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, argb(0xF0, if ((dx * 7 + dy * 3) % 11 == 0) 0xE4E2D2 else 0xF4F1E2))
                    d <= MOON_R + 3 -> graphics.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, argb(((MOON_R + 3 - d) * 14).toInt(), 0xFFF6D8))
                }
            }
        }
    }

    private fun garland(graphics: GuiGraphicsExtractor, now: Long) {
        var x = 0
        val span = GARLAND_SPAN
        while (x <= width) {
            val within = (x % span).toFloat() / span
            val sag = (4f * within * (1f - within) * GARLAND_DROP).toInt()
            graphics.fill(x, sag, x + 1, sag + 1, argb(0xFF, WIRE))
            x++
        }
        var bulb = 0
        var bx = span / 4
        while (bx < width) {
            val within = (bx % span).toFloat() / span
            val sag = (4f * within * (1f - within) * GARLAND_DROP).toInt()
            val colour = GARLAND_BULBS[bulb % GARLAND_BULBS.size]
            val glow = 0.55 + 0.45 * sin(now / 600.0 + bulb * 1.7)
            graphics.fill(bx - 1, sag + 1, bx + 2, sag + 2, argb(0xFF, CAP))
            graphics.fill(bx - 3, sag, bx + 4, sag + 9, argb((26 * glow).toInt(), colour))
            graphics.fill(bx - 1, sag + 2, bx + 2, sag + 6, argb((150 + 105 * glow).toInt(), colour))
            graphics.fill(bx, sag + 6, bx + 1, sag + 7, argb((150 + 105 * glow).toInt(), colour))
            bulb++
            bx += span / 2
        }
    }

    private fun blackness(): Float {
        val seconds = seconds()
        return minOf((seconds / BLACK_FADE_SECONDS).coerceIn(0f, 1f), ((lengthSeconds() - seconds) / BLACK_FADE_SECONDS).coerceIn(0f, 1f))
    }

    private fun fade(): Float {
        val seconds = seconds() - BLACK_FADE_SECONDS
        val left = lengthSeconds() - BLACK_FADE_SECONDS - seconds()
        return minOf((seconds / FADE_IN_SECONDS).coerceIn(0f, 1f), (left / FADE_OUT_SECONDS).coerceIn(0f, 1f))
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val fade = fade()
        val centre = width / 2
        val scrolled = ((seconds() - BLACK_FADE_SECONDS).coerceAtLeast(0f) * SPEED).coerceAtMost(stopScroll()).toInt()
        var y = height - scrolled
        star(graphics, centre, y - 16, fade)
        centred(graphics, "Danke fürs Mitspielen!", centre, y, TITLE_SCALE, Vignette.alpha(GOLD, fade))
        centred(graphics, "Hide & Seek  ·  Weihnachten 2026", centre, y + 30, 1f, Vignette.alpha(FROST, fade))
        y += HEADER_HEIGHT
        for (entry in entries) {
            if (isGroup(entry)) {
                group(graphics, entry.name, centre, y + GROUP_TOP, fade)
            } else {
                centred(graphics, entry.name, centre, y, NAME_SCALE, Vignette.alpha(WHITE, fade))
                val roles = roles(entry)
                if (roles.isNotEmpty()) {
                    centred(graphics, roles, centre, y + 16, 1f, Vignette.alpha(if (AMOUNT.matches(roles)) GOLD else FROST, fade))
                }
            }
            y += rowHeight(entry)
        }
        y += OUTRO_GAP
        star(graphics, centre, y - 16, fade)
        centred(graphics, "Frohe Weihnachten", centre, y, TITLE_SCALE, Vignette.alpha(GOLD, fade))
        centred(graphics, "und bis zum nächsten Event", centre, y + 30, 1f, Vignette.alpha(FROST, fade))
        val w = minOf(LOGO_SHOWN_W, width - 40)
        val h = w * LOGO_H / LOGO_W
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, centre - w / 2, y + 52, 0f, 0f, w, h, LOGO_W, LOGO_H, LOGO_W, LOGO_H,
            Vignette.alpha(WHITE, fade * edge(y + 52 + h)))
        val hint = "ESC zum Ausblenden"
        graphics.text(font, hint, width - HINT_EDGE - font.width(hint), HINT_EDGE + GARLAND_DROP + 6, Vignette.alpha(FROST, fade * 0.6f), false)
        super.extractRenderState(graphics, mouseX, mouseY, delta)
    }

    private fun edge(y: Int): Float =
        minOf((y - EDGE_TOP) / EDGE_SOFT, (height - EDGE_BOTTOM - y) / EDGE_SOFT).coerceIn(0f, 1f)

    private fun star(graphics: GuiGraphicsExtractor, x: Int, y: Int, shown: Float) {
        val fade = shown * edge(y)
        if (fade <= 0f) return
        val glow = 0.6 + 0.4 * sin(System.currentTimeMillis() / 420.0)
        val core = Vignette.alpha(GOLD, fade)
        val ray = Vignette.alpha(GOLD, fade * (0.35f + 0.4f * glow.toFloat()))
        graphics.fill(x - 1, y - 1, x + 2, y + 2, core)
        graphics.fill(x - 5, y, x + 6, y + 1, ray)
        graphics.fill(x, y - 5, x + 1, y + 6, ray)
    }

    private fun group(graphics: GuiGraphicsExtractor, title: String, x: Int, y: Int, shown: Float) {
        val fade = shown * edge(y)
        if (fade <= 0f) return
        val text = title.uppercase()
        val half = (font.width(text) * GROUP_SCALE / 2f).toInt()
        val line = y + (font.lineHeight * GROUP_SCALE / 2f).toInt() - 1
        val colour = Vignette.alpha(GOLD, fade * GROUP_LINE_ALPHA)
        graphics.fill(x - half - GROUP_LINE_GAP - GROUP_LINE, line, x - half - GROUP_LINE_GAP, line + 1, colour)
        graphics.fill(x + half + GROUP_LINE_GAP, line, x + half + GROUP_LINE_GAP + GROUP_LINE, line + 1, colour)
        graphics.fill(x - half - GROUP_LINE_GAP - GROUP_LINE - 3, line - 1, x - half - GROUP_LINE_GAP - GROUP_LINE, line + 2, colour)
        graphics.fill(x + half + GROUP_LINE_GAP + GROUP_LINE, line - 1, x + half + GROUP_LINE_GAP + GROUP_LINE + 3, line + 2, colour)
        centred(graphics, text, x, y, GROUP_SCALE, Vignette.alpha(RED, fade))
    }

    private fun centred(graphics: GuiGraphicsExtractor, text: String, x: Int, y: Int, scale: Float, full: Int) {
        val seen = edge(y)
        if (seen <= 0f) return
        val colour = Vignette.alpha(full, ((full ushr 24) / 255f) * seen)
        graphics.pose().pushMatrix()
        graphics.pose().translate(x.toFloat(), y.toFloat())
        graphics.pose().scale(scale, scale)
        graphics.text(font, text, -font.width(text) / 2, 0, colour, true)
        graphics.pose().popMatrix()
    }

    private companion object {
        val LOGO: Identifier = HideAndSeek.id("textures/ui/xmas/logo.png")
        const val LOGO_W = 1200
        const val LOGO_H = 330
        const val LOGO_SHOWN_W = 220

        const val NIGHT_TOP = 0xFF060B1C.toInt()
        const val NIGHT_LOW = 0xFF1A2347.toInt()
        const val EDGE_TOP = 34
        const val EDGE_BOTTOM = 44
        const val EDGE_SOFT = 26f
        const val BLACK = 0xFF000000.toInt()
        const val BLACK_FADE_SECONDS = 0.6f
        const val HINT_EDGE = 8
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GOLD = 0xFFF2C65A.toInt()
        const val RED = 0xFFE8394A.toInt()
        const val FROST = 0xFFB9C6DE.toInt()
        const val WIRE = 0x1C2A20
        const val CAP = 0x9AA0A8
        val GARLAND_BULBS = intArrayOf(0xE8394A, 0xF2C65A, 0xFFF4DC, 0x6FB6FF)
        const val GARLAND_SPAN = 120
        const val GARLAND_DROP = 14
        const val MOON_R = 11
        const val MOON_EDGE = 28
        const val GROUND_RISE = 34

        const val SPEED = 24f
        const val HOLD_SECONDS = 8f
        const val FADE_IN_SECONDS = 1.2f
        const val FADE_OUT_SECONDS = 2.5f

        const val TITLE_SCALE = 2.6f
        const val NAME_SCALE = 1.6f
        const val HEADER_HEIGHT = 74
        const val ENTRY_HEIGHT = 40
        const val GROUP_HEIGHT = 46
        const val GROUP_TOP = 12
        const val GROUP_SCALE = 1.25f
        const val GROUP_LINE = 30
        const val GROUP_LINE_GAP = 10
        const val GROUP_LINE_ALPHA = 0.7f
        const val GROUP_MARK = "::group"
        val AMOUNT = Regex("^[0-9][0-9.,]*\\s?[KkMmBb].*")
        const val OUTRO_GAP = 48
        const val OUTRO_HEIGHT = 132

        const val MUSIC_DELAY_TICKS = 16
        const val SIXTEENTH = 4
        const val BAR = SIXTEENTH * 12
        const val MELODY_VOLUME = 0.42f
        const val HARP_VOLUME = 0.2f
        const val BASS_VOLUME = 0.32f

        val MELODY = arrayOf(
            intArrayOf(1, 3, 3, 1, 1, 2, -2, 6),
            intArrayOf(1, 3, 3, 1, 1, 2, -2, 6),
            intArrayOf(8, 4, 8, 2, 5, 6),
            intArrayOf(6, 4, 6, 2, 1, 6),
            intArrayOf(3, 4, 3, 2, 6, 3, 5, 1, 3, 2),
            intArrayOf(1, 3, 3, 1, 1, 2, -2, 6),
            intArrayOf(3, 4, 3, 2, 6, 3, 5, 1, 3, 2),
            intArrayOf(1, 3, 3, 1, 1, 2, -2, 6),
            intArrayOf(8, 4, 8, 2, 11, 3, 8, 1, 5, 2),
            intArrayOf(6, 6, 10, 6),
            intArrayOf(6, 3, 1, 1, -2, 2, 1, 3, -1, 1, -4, 2),
            intArrayOf(-6, 12),
        )
        val CHORDS = arrayOf(
            intArrayOf(-6, -2, 1), intArrayOf(-6, -2, 1), intArrayOf(-5, -1, 1), intArrayOf(-6, -2, 1),
            intArrayOf(-1, 3, 6), intArrayOf(-6, -2, 1), intArrayOf(-1, 3, 6), intArrayOf(-6, -2, 1),
            intArrayOf(-5, -1, 1), intArrayOf(-6, -2, 1), intArrayOf(-5, -1, 1), intArrayOf(-6, -2, 1),
        )
        val ROOTS = intArrayOf(-6, -6, 1, -6, -1, -6, -1, -6, 1, -6, 1, -6)
        const val LOOP_TICKS = BAR * 13

        private val SONG: List<Note> = buildList {
            MELODY.forEachIndexed { bar, notes ->
                var at = bar * BAR
                for (i in notes.indices step 2) {
                    add(Note(at, SoundEvents.NOTE_BLOCK_BELL, notes[i], MELODY_VOLUME))
                    at += notes[i + 1] * SIXTEENTH
                }
                add(Note(bar * BAR, SoundEvents.NOTE_BLOCK_BASS, ROOTS[bar], BASS_VOLUME))
                for (beat in intArrayOf(0, 6)) {
                    CHORDS[bar].forEachIndexed { k, tone ->
                        add(Note(bar * BAR + beat * SIXTEENTH + k * 2, SoundEvents.NOTE_BLOCK_HARP, tone, HARP_VOLUME))
                    }
                }
            }
        }
    }
}

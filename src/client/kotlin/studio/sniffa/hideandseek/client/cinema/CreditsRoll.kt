package studio.sniffa.hideandseek.client.cinema

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvents
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import studio.sniffa.hideandseek.net.payload.cinema.CreditsPayload
import kotlin.math.sin
import kotlin.random.Random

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

    private class Flake(val x: Float, val y: Float, val size: Int, val speed: Float, val sway: Float, val alpha: Float)

    private val openedAt = System.currentTimeMillis()
    private val flakes = Random(openedAt).let { random ->
        List(FLAKES) {
            Flake(random.nextFloat(), random.nextFloat(), 1 + random.nextInt(2), 0.6f + random.nextFloat() * 0.8f,
                random.nextFloat() * 6.28f, 0.25f + random.nextFloat() * 0.55f)
        }
    }
    private var ticks = 0
    private var step = 0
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
        ticks++
        if (ticks % STEP_TICKS == 0) {
            music()
        }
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

    private fun stopScroll(): Float = height / 2f + contentHeight() - OUTRO_HEIGHT / 2f

    private fun lengthSeconds(): Float = BLACK_FADE_SECONDS + stopScroll() / SPEED + HOLD_SECONDS + FADE_OUT_SECONDS

    private fun music() {
        val chord = CHORDS[(step / ARPEGGIO.size) % CHORDS.size]
        val beat = step % ARPEGGIO.size
        val fade = (1f - ((seconds() - (lengthSeconds() - FADE_OUT_SECONDS)) / FADE_OUT_SECONDS)).coerceIn(0f, 1f) *
            (seconds() / FADE_IN_SECONDS).coerceIn(0f, 1f)
        val sounds = Minecraft.getInstance().soundManager
        if (beat == 0) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(chord[0]), BASS_VOLUME * fade))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_FLUTE.value(), pitch(chord[3]), FLUTE_VOLUME * fade))
        }
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(chord[ARPEGGIO[beat]]), HARP_VOLUME * fade))
        if (beat == 2 && (step / ARPEGGIO.size) % 2 == 1) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch(chord[4]), CHIME_VOLUME * fade))
        }
        step++
    }

    private fun pitch(semitone: Int): Float = Math.pow(2.0, semitone / 12.0).toFloat()

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val fade = fade()
        graphics.fill(0, 0, width, height, Vignette.alpha(BACKDROP, blackness()))
        val seconds = seconds()
        for (flake in flakes) {
            val y = ((flake.y + seconds * FALL_PER_SECOND * flake.speed) % 1f) * height
            val x = flake.x * width + sin(seconds * 1.4f + flake.sway) * 6f
            graphics.fill(x.toInt(), y.toInt(), x.toInt() + flake.size, y.toInt() + flake.size, Vignette.alpha(SNOW, flake.alpha * fade * SNOW_STRENGTH))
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
        centred(graphics, "Danke fürs Mitspielen!", centre, y, TITLE_SCALE, Vignette.alpha(GREEN, fade))
        centred(graphics, "Hide & Seek · Weihnachten 2026", centre, y + 30, 1f, Vignette.alpha(MUTED, fade))
        y += HEADER_HEIGHT
        for (entry in entries) {
            if (isGroup(entry)) {
                group(graphics, entry.name, centre, y + GROUP_TOP, fade)
            } else {
                centred(graphics, entry.name, centre, y, NAME_SCALE, Vignette.alpha(WHITE, fade))
                val roles = roles(entry)
                if (roles.isNotEmpty()) {
                    centred(graphics, roles, centre, y + 16, 1f, Vignette.alpha(MUTED, fade))
                }
            }
            y += rowHeight(entry)
        }
        y += OUTRO_GAP
        centred(graphics, "Frohe Weihnachten", centre, y, TITLE_SCALE, Vignette.alpha(WHITE, fade))
        centred(graphics, "und bis zum nächsten Event", centre, y + 30, 1f, Vignette.alpha(MUTED, fade))
        val w = minOf(LOGO_SHOWN_W, width - 40)
        val h = w * LOGO_H / LOGO_W
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, centre - w / 2, y + 52, 0f, 0f, w, h, LOGO_W, LOGO_H, LOGO_W, LOGO_H,
            Vignette.alpha(WHITE, fade))
        val hint = "ESC zum Ausblenden"
        graphics.text(font, hint, width - HINT_EDGE - font.width(hint), height - HINT_EDGE - font.lineHeight, Vignette.alpha(QUIET, fade * 0.7f), false)
        super.extractRenderState(graphics, mouseX, mouseY, delta)
    }

    private fun group(graphics: GuiGraphicsExtractor, title: String, x: Int, y: Int, fade: Float) {
        if (y < -40 || y > height + 40) return
        val text = title.uppercase()
        val half = (font.width(text) * GROUP_SCALE / 2f).toInt()
        val line = y + (font.lineHeight * GROUP_SCALE / 2f).toInt()
        val colour = Vignette.alpha(GREEN, fade * GROUP_LINE_ALPHA)
        graphics.fill(x - half - GROUP_LINE_GAP - GROUP_LINE, line, x - half - GROUP_LINE_GAP, line + 1, colour)
        graphics.fill(x + half + GROUP_LINE_GAP, line, x + half + GROUP_LINE_GAP + GROUP_LINE, line + 1, colour)
        centred(graphics, text, x, y, GROUP_SCALE, Vignette.alpha(GREEN, fade))
    }

    private fun centred(graphics: GuiGraphicsExtractor, text: String, x: Int, y: Int, scale: Float, colour: Int) {
        if (y < -40 || y > height + 40) return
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

        const val BACKDROP = 0xFF08110C.toInt()
        const val BLACK_FADE_SECONDS = 0.6f
        const val HINT_EDGE = 8
        const val SNOW_STRENGTH = 0.35f
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GREEN = Palette.BRAND
        const val MUTED = Palette.MUTED
        const val QUIET = 0xFF6F7F75.toInt()
        const val SNOW = 0xFFE6F5EA.toInt()

        const val FLAKES = 110
        const val FALL_PER_SECOND = 0.06f
        const val SPEED = 24f
        const val HOLD_SECONDS = 3f
        const val FADE_IN_SECONDS = 1.2f
        const val FADE_OUT_SECONDS = 2f

        const val TITLE_SCALE = 2.6f
        const val NAME_SCALE = 1.6f
        const val HEADER_HEIGHT = 70
        const val ENTRY_HEIGHT = 40
        const val GROUP_HEIGHT = 46
        const val GROUP_TOP = 12
        const val GROUP_SCALE = 1.25f
        const val GROUP_LINE = 36
        const val GROUP_LINE_GAP = 10
        const val GROUP_LINE_ALPHA = 0.5f
        const val GROUP_MARK = "::group"
        const val OUTRO_GAP = 40
        const val OUTRO_HEIGHT = 132

        const val STEP_TICKS = 12
        val ARPEGGIO = intArrayOf(1, 2, 3, 2)
        val CHORDS = arrayOf(
            intArrayOf(2, -10, -6, -3, 9),
            intArrayOf(-3, -3, 1, 4, 9),
            intArrayOf(-1, -1, 2, 6, 11),
            intArrayOf(-5, -5, -1, 2, 7),
        )
        const val HARP_VOLUME = 0.35f
        const val BASS_VOLUME = 0.4f
        const val FLUTE_VOLUME = 0.12f
        const val CHIME_VOLUME = 0.18f
    }
}

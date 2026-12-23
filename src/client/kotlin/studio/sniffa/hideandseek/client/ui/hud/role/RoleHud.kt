package studio.sniffa.hideandseek.client.ui.hud.role

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.hud.QuestLine
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.GOLD
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.ICON
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.ICON_GAP
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.MARGIN
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.POP_MILLIS
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.POP_SCALE
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.TITLE
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.blend
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.ease
import studio.sniffa.hideandseek.client.ui.text.SpacedText
import studio.sniffa.hideandseek.client.ui.theme.Palette

object RoleHud {

    private val GIFT: Identifier = HideAndSeek.id("hud/gift")
    private val HAT: Identifier = HideAndSeek.id("hud/hat")

    private const val CLOCK_SCALE = 2f
    private const val CLOCK_HEIGHT = 16
    private const val LINE_WIDTH = 72
    private const val LINE_HEIGHT = 1
    private const val SIDE_GAP = 14
    private const val SLIDE_OFFSET = 24
    private const val BOSS_GAP = 4
    private const val QUEST_GAP = 5

    private const val SLIDE_MILLIS = 380f
    private const val FLASH_MILLIS = 1_200L
    private const val TICK_MILLIS = 650f
    private const val FINAL_SECONDS = 10

    private const val TRACK = 0x30FFFFFF

    private var shownProgress = 1f
    private var drawnAt = 0L
    private var lastRemaining = -1
    private var remainingChangedAt = 0L
    private var runningSince = 0L
    private var lastSecond = -1
    private var secondChangedAt = 0L
    private var bossBelow = 0

    fun install() {
        HudElementRegistry.addLast(HideAndSeek.id("role_hud")) { graphics, _ ->
            val minecraft = Minecraft.getInstance()

            if (minecraft.gui.hud.isHidden || minecraft.debugOverlay.showDebugScreen()) return@addLast
            if (!RoundState.running) {
                lastRemaining = -1
                runningSince = 0L
                RoleCorner.reset()
                val quest = QuestLine.draw(graphics, minecraft.font, graphics.guiWidth() / 2, MARGIN)
                bossBelow = if (quest > 0) MARGIN + quest + BOSS_GAP else 0
                return@addLast
            }

            draw(graphics, minecraft.font, RoleLook.current())
        }
    }

    fun bossOffset(): Int = bossBelow

    private fun phaseLabel(): Pair<String, Int> = when (RoundState.clock) {
        RoundState.Clock.HIDING -> "ᴠᴇʀꜱᴛᴇᴄᴋᴇɴ" to Palette.BRAND
        RoundState.Clock.HUNT -> if (RoundState.finale) "ꜰɪɴᴀʟᴇ" to GOLD else "ᴊᴀɢᴅ" to Palette.ERROR
        RoundState.Clock.PAUSED -> "ᴘᴀᴜꜱᴇ" to Palette.WARNING
    }

    private fun finalCountdown(): Boolean =
        RoundState.clock == RoundState.Clock.HIDING && RoundState.clockSeconds <= FINAL_SECONDS

    private fun clockColour(): Int = when {
        RoundState.clock == RoundState.Clock.PAUSED -> Palette.WARNING
        finalCountdown() -> Palette.ERROR
        else -> TITLE
    }

    private fun draw(graphics: GuiGraphicsExtractor, font: Font, look: RoleLook) {
        val now = System.currentTimeMillis()
        val remaining = RoundState.remainingHiders
        val points = RoundState.points
        track(look, now, remaining, points)

        val fade = ease(((now - runningSince) / SLIDE_MILLIS).coerceIn(0f, 1f))
        val slide = ((1f - fade) * SLIDE_OFFSET).toInt()
        val centre = graphics.guiWidth() / 2
        var row = MARGIN - slide

        row = drawClock(graphics, font, centre, row, remaining, now)
        row = drawHeading(graphics, font, look, centre, row)

        line(graphics, centre - LINE_WIDTH / 2, row, centre + LINE_WIDTH / 2, smoothed(now))
        row += LINE_HEIGHT

        val quest = QuestLine.draw(graphics, font, centre, row + QUEST_GAP)
        if (quest > 0) row += QUEST_GAP + quest

        bossBelow = (row + BOSS_GAP).coerceAtLeast(0)

        RoleCorner.draw(graphics, font, look, points, now)
    }

    private fun track(look: RoleLook, now: Long, remaining: Int, points: Int?) {
        if (runningSince == 0L) runningSince = now

        if (lastRemaining >= 0 && remaining != lastRemaining) {
            remainingChangedAt = now
        }
        lastRemaining = remaining

        RoleCorner.trackPoints(points, now)

        if (RoundState.clockSeconds != lastSecond) {
            lastSecond = RoundState.clockSeconds
            secondChangedAt = now
        }

        RoleCorner.trackReady(look, now)
    }

    private fun drawClock(graphics: GuiGraphicsExtractor, font: Font, centre: Int, row: Int, remaining: Int, now: Long): Int {
        val tick = if (finalCountdown()) 1f - ((now - secondChangedAt) / TICK_MILLIS).coerceIn(0f, 1f) else 0f
        val clock = clock(RoundState.clockSeconds)
        val baseWidth = font.width(clock) * CLOCK_SCALE
        val clockScale = CLOCK_SCALE * (1f + 0.12f * ease(tick))
        val clockWidth = font.width(clock) * clockScale
        graphics.pose().pushMatrix()
        graphics.pose().translate(centre - clockWidth / 2f, row.toFloat() - CLOCK_HEIGHT * (clockScale / CLOCK_SCALE - 1f) / 2f)
        graphics.pose().scale(clockScale, clockScale)
        graphics.text(font, clock, 0, 0, clockColour(), true)
        graphics.pose().popMatrix()

        val statRow = row + (CLOCK_HEIGHT - ICON) / 2
        val hiders = remaining.toString()
        stat(graphics, font, (centre - baseWidth / 2f).toInt() - SIDE_GAP - statWidth(font, hiders), statRow, GIFT, hiders, now)
        stat(graphics, font, (centre + baseWidth / 2f).toInt() + SIDE_GAP, statRow, HAT, RoundState.seekers.toString(), null)
        return row + CLOCK_HEIGHT + 2
    }

    private fun drawHeading(graphics: GuiGraphicsExtractor, font: Font, look: RoleLook, centre: Int, row: Int): Int {
        val (phase, phaseColour) = phaseLabel()
        val separator = " · "
        val headWidth = SpacedText.width(font, look.title) + font.width(separator) + SpacedText.width(font, phase)
        var x = centre - headWidth / 2
        x = SpacedText.draw(graphics, font, look.title, x, row, look.colour)
        graphics.text(font, separator, x, row, Palette.MUTED, true)
        x += font.width(separator)
        SpacedText.draw(graphics, font, phase, x, row, phaseColour)
        return row + font.lineHeight + 2
    }

    private fun stat(graphics: GuiGraphicsExtractor, font: Font, atX: Int, row: Int, icon: Identifier, count: String, now: Long?): Int {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, atX, row, ICON, ICON)
        val x = atX + ICON + ICON_GAP

        val since = now?.let { (it - remainingChangedAt).toFloat() } ?: Float.MAX_VALUE
        val pop = 1f - (since / POP_MILLIS).coerceIn(0f, 1f)
        val scale = 1f + POP_SCALE * ease(pop)
        val calm = if (now != null && RoundState.finale) GOLD else TITLE
        val colour = if (now != null && since < FLASH_MILLIS) blend(Palette.ERROR, calm, since / FLASH_MILLIS) else calm
        val countWidth = font.width(count)

        graphics.pose().pushMatrix()
        graphics.pose().translate(x + countWidth / 2f, row + 1 + font.lineHeight / 2f)
        graphics.pose().scale(scale, scale)
        graphics.text(font, count, -countWidth / 2, -font.lineHeight / 2, colour, true)
        graphics.pose().popMatrix()
        return x + countWidth
    }

    private fun statWidth(font: Font, count: String): Int = ICON + ICON_GAP + font.width(count)

    private fun line(graphics: GuiGraphicsExtractor, from: Int, row: Int, to: Int, progress: Float) {
        graphics.fill(from, row, to, row + LINE_HEIGHT, TRACK)
        val filled = to - ((to - from) * progress).toInt()
        if (filled < to) graphics.fill(filled, row, to, row + LINE_HEIGHT, if (RoundState.finale) GOLD else TITLE)
    }

    private fun smoothed(now: Long): Float {
        val target = if (RoundState.finale) RoundState.finaleProgress else RoundState.progress
        val elapsed = if (drawnAt == 0L) 1f else ((now - drawnAt) / 1000f).coerceIn(0f, 1f)
        drawnAt = now
        shownProgress += (target - shownProgress) * (elapsed * 6f).coerceAtMost(1f)
        return shownProgress.coerceIn(0f, 1f)
    }

    private fun clock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
}

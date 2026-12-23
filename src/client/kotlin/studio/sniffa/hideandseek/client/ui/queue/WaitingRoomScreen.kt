package studio.sniffa.hideandseek.client.ui.queue

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess
import net.minecraft.client.gui.screens.dialog.DialogScreen
import net.minecraft.network.chat.Component
import net.minecraft.server.dialog.NoticeDialog
import net.minecraft.util.Util
import studio.sniffa.hideandseek.client.ui.theme.Palette
import studio.sniffa.hideandseek.client.ui.title.WinterScene
import studio.sniffa.hideandseek.client.ui.title.winter.GiftButtons
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleGround
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSky
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSnow
import java.util.Optional

class WaitingRoomScreen(
    previous: Screen?,
    dialog: NoticeDialog,
    private val access: DialogConnectionAccess,
    private val place: WaitingRoom.Place,
) : DialogScreen<NoticeDialog>(previous, dialog, access) {

    private lateinit var leave: Button

    override fun repositionElements() {
        clearWidgets()
        leave = addRenderableWidget(
            Button.builder(Component.translatable("queue.hideandseek.leave")) {
                access.sendCustomAction(WaitingRoom.LEAVE, Optional.empty())
            }
                .bounds(width / 2 - LEAVE_WIDTH / 2, minOf(top() + LEAVE_TOP, height - LEAVE_HEIGHT - 6), LEAVE_WIDTH, LEAVE_HEIGHT)
                .build()
        )
    }

    override fun tick() {
        super.tick()
        WaitingRoom.seen()
        previousScreen()?.tick()
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        WinterScene.back(graphics, width, height)
        graphics.fill(0, 0, width, height, argb(NIGHT_ALPHA, TitleSky.NIGHT))
        val middle = top() + NUMBER_TOP + SnowNumber.HEIGHT
        graphics.fillGradient(0, middle - BAND, width, middle, argb(0, TitleSky.NIGHT), argb(BAND_ALPHA, TitleSky.NIGHT))
        graphics.fillGradient(0, middle, width, middle + BAND, argb(BAND_ALPHA, TitleSky.NIGHT), argb(0, TitleSky.NIGHT))
        TitleGround.draw(graphics, width, height)
        TitleSnow.fall(graphics, width, height, Util.getMillis(), TitleSnow.NEAR)
        WinterScene.logoAbove(graphics, width, top(), 1f)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, delta)
        val now = Util.getMillis()
        val centre = width / 2
        number(graphics, centre, now)
        graphics.centeredText(font, headline(now), centre, top() + HEADLINE_TOP, Palette.TEXT)
        graphics.centeredText(font, Component.translatable("queue.hideandseek.hint." + state()), centre, top() + HINT_TOP, SOFT)
        GiftButtons.draw(graphics, listOf(leave), { false }, now)
    }

    private fun number(graphics: GuiGraphicsExtractor, centre: Int, now: Long) {
        graphics.centeredText(font, Component.translatable("queue.hideandseek.place"), centre, top(), SOFT)
        val moved = ((now - WaitingRoom.movedAt) / MOVE_MILLIS).coerceIn(0f, 1f)
        val scale = 1f + MOVE_SWELL * (1f - moved) * (1f - moved)
        graphics.pose().pushMatrix()
        graphics.pose().translate(centre.toFloat(), top() + NUMBER_TOP + SnowNumber.HEIGHT / 2f)
        graphics.pose().scale(scale, scale)
        graphics.pose().translate(0f, -SnowNumber.HEIGHT / 2f)
        SnowNumber.draw(graphics, place.number)
        graphics.pose().popMatrix()
    }

    private fun state(): String = when {
        place.state == "full" && place.opensAt >= 0 -> "behind"
        place.state in STATES -> place.state
        else -> "go"
    }

    private fun headline(now: Long): Component {
        val left = (place.opensAt - now + 999) / 1000
        return when {
            place.opensAt < 0 && place.number == 1 -> Component.translatable("queue.hideandseek.next")
            place.opensAt < 0 -> Component.translatable("queue.hideandseek.waiting", place.all)
            left <= 0 -> Component.translatable("queue.hideandseek.opens_now")
            else -> Component.translatable("queue.hideandseek.opens_in", "%d:%02d".format(left / 60, left % 60))
        }
    }

    private fun top(): Int = height / 4 + 52

    private companion object {
        val STATES = setOf("go", "soon", "full")

        const val SOFT = 0xFFC4D2EE.toInt()

        const val NIGHT_ALPHA = 0x58
        const val BAND_ALPHA = 0x78
        const val BAND = 90
        const val NUMBER_TOP = 15
        const val MOVE_MILLIS = 350f
        const val MOVE_SWELL = 0.18f
        const val HEADLINE_TOP = 68
        const val HINT_TOP = 81
        const val LEAVE_TOP = 102
        const val LEAVE_WIDTH = 120
        const val LEAVE_HEIGHT = 20
    }
}

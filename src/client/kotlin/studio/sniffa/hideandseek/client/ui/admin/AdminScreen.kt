package studio.sniffa.hideandseek.client.ui.admin

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import org.lwjgl.glfw.GLFW
import studio.sniffa.hideandseek.client.math.Easing.smooth
import studio.sniffa.hideandseek.client.setup.Keybindings
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.APPEAR_DROP
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.APPEAR_MILLIS
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.BACKDROP
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.CLICK_VOLUME
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.EDGE
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.FLASH_HOLD_MILLIS
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.FLASH_MILLIS
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.FOOTER_HEIGHT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.HEADER_HEIGHT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.HINT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.MARGIN
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.PAD
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.PANEL
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.PANEL_HEIGHT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.PANEL_WIDTH
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.RULE
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.RUN_PITCH
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.SIDEBAR_WIDTH
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.SUBTITLE
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TAB_CHOSEN
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TAB_HEIGHT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TAB_HOVER
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TAB_PITCH
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TITLE
import studio.sniffa.hideandseek.client.ui.admin.border.BorderPanel
import studio.sniffa.hideandseek.client.ui.admin.widget.ActionGrid
import studio.sniffa.hideandseek.client.ui.admin.widget.AdminScroll
import studio.sniffa.hideandseek.client.ui.admin.widget.HitAreas
import studio.sniffa.hideandseek.client.ui.admin.widget.PlayerList
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.min

class AdminScreen : Screen(Component.literal("Admin")) {

    private val openedAt = System.currentTimeMillis()
    private val hits = HitAreas()
    private val scroll = AdminScroll()
    private val grid = ActionGrid(hits, scroll, ::act)
    private val players = PlayerList(hits, scroll, ::run)
    private val border = BorderPanel(hits, ::run)
    private var flash: String? = null
    private var flashAt = 0L

    override fun isPauseScreen(): Boolean = false

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        graphics.fill(0, 0, width, height, BACKDROP)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        hits.clear()
        val appear = smooth(((System.currentTimeMillis() - openedAt) / APPEAR_MILLIS).coerceIn(0f, 1f))
        val panelWidth = min(PANEL_WIDTH, width - MARGIN * 2)
        val panelHeight = min(PANEL_HEIGHT, height - MARGIN * 2)
        val left = (width - panelWidth) / 2
        val top = (height - panelHeight) / 2 + ((1f - appear) * APPEAR_DROP).toInt()

        graphics.fill(left, top, left + panelWidth, top + panelHeight, Vignette.alpha(PANEL, appear))
        outline(graphics, left, top, left + panelWidth, top + panelHeight, Vignette.alpha(EDGE, appear))
        graphics.fill(left, top, left + panelWidth, top + 1, Vignette.alpha(Palette.ACCENT, appear))

        header(graphics, left, top, panelWidth, appear)

        val bodyTop = top + HEADER_HEIGHT
        val bodyBottom = top + panelHeight - FOOTER_HEIGHT
        graphics.fill(left, bodyTop, left + panelWidth, bodyTop + 1, Vignette.alpha(RULE, appear))
        tabs(graphics, left, bodyTop, bodyBottom, mouseX, mouseY, appear)
        graphics.fill(left + SIDEBAR_WIDTH, bodyTop, left + SIDEBAR_WIDTH + 1, bodyBottom, Vignette.alpha(RULE, appear))

        val contentLeft = left + SIDEBAR_WIDTH + PAD
        val contentRight = left + panelWidth - PAD
        val tab = AdminActions.TABS[selected]
        if (tab == AdminActions.BORDER_TAB) {
            border.draw(graphics, font, contentLeft, bodyTop + PAD, contentRight, bodyBottom - PAD / 2, mouseX, mouseY, appear)
        } else if (tab == AdminActions.PLAYERS_TAB) {
            players.draw(graphics, font, contentLeft, bodyTop + PAD, contentRight, bodyBottom - PAD / 2, mouseX, mouseY, appear)
        } else {
            grid.draw(graphics, font, AdminActions.SECTIONS.first { it.tab == tab }, contentLeft, bodyTop + PAD, contentRight, bodyBottom,
                mouseX, mouseY, appear)
        }

        footer(graphics, left, top + panelHeight - FOOTER_HEIGHT, panelWidth, appear)
        super.extractRenderState(graphics, mouseX, mouseY, delta)
    }

    private fun header(graphics: GuiGraphicsExtractor, left: Int, top: Int, width: Int, appear: Float) {
        val middle = top + HEADER_HEIGHT / 2 - font.lineHeight / 2 + 1
        graphics.fill(left + PAD, middle + 1, left + PAD + 5, middle + 6, Vignette.alpha(Palette.ACCENT, appear))
        graphics.text(font, TITLE, left + PAD + 10, middle, Vignette.alpha(Palette.TEXT, appear), false)
        graphics.text(font, SUBTITLE, left + PAD + 10 + font.width(TITLE) + 8, middle, Vignette.alpha(Palette.MUTED, appear), false)
        val online = Minecraft.getInstance().connection?.onlinePlayers?.size ?: 0
        val right = "$online online"
        graphics.text(font, right, left + width - PAD - font.width(right), middle, Vignette.alpha(Palette.DETAIL, appear), false)
    }

    private fun footer(graphics: GuiGraphicsExtractor, left: Int, top: Int, width: Int, appear: Float) {
        graphics.fill(left, top, left + width, top + 1, Vignette.alpha(RULE, appear))
        val y = top + (FOOTER_HEIGHT - font.lineHeight) / 2 + 1
        val message = flash
        val since = System.currentTimeMillis() - flashAt
        if (message != null && since < FLASH_MILLIS) {
            val fade = (1f - (since - FLASH_HOLD_MILLIS).coerceAtLeast(0L) / (FLASH_MILLIS - FLASH_HOLD_MILLIS).toFloat()) * appear
            graphics.text(font, "✔ $message", left + PAD, y, Vignette.alpha(Palette.BRAND, fade), false)
        } else {
            graphics.text(font, HINT, left + PAD, y, Vignette.alpha(Palette.MUTED, appear), false)
        }
    }

    private fun tabs(graphics: GuiGraphicsExtractor, left: Int, top: Int, bottom: Int, mouseX: Int, mouseY: Int, appear: Float) {
        var y = top + PAD / 2
        AdminActions.TABS.forEachIndexed { index, tab ->
            val x0 = left + 1
            val x1 = left + SIDEBAR_WIDTH
            val y1 = y + TAB_HEIGHT
            val chosen = index == selected
            val hovered = mouseX in x0 until x1 && mouseY in y until y1
            if (chosen) {
                graphics.fill(x0, y, x1, y1, Vignette.alpha(TAB_CHOSEN, appear))
                graphics.fill(x0, y, x0 + 2, y1, Vignette.alpha(Palette.ACCENT, appear))
            } else if (hovered) {
                graphics.fill(x0, y, x1, y1, Vignette.alpha(TAB_HOVER, appear))
            }
            val colour = if (chosen) Palette.TEXT else if (hovered) Palette.LABEL else Palette.DETAIL
            graphics.text(font, tab, x0 + PAD, y + (TAB_HEIGHT - font.lineHeight) / 2 + 1, Vignette.alpha(colour, appear), false)
            hits.add(x0, y, x1, y1) {
                if (selected != index) {
                    selected = index
                    scroll.offset = 0
                    click(TAB_PITCH)
                }
            }
            y = y1 + 1
            if (y + TAB_HEIGHT > bottom) return
        }
    }

    private fun act(action: AdminActions.Action) {
        val target = action.opens
        if (target != null) {
            selected = AdminActions.TABS.indexOf(target).coerceAtLeast(0)
            scroll.offset = 0
            click(TAB_PITCH)
        } else {
            run(action.command, action.title, action.closes)
        }
    }

    private fun run(command: String, label: String, closes: Boolean) {
        val player = Minecraft.getInstance().player ?: return
        player.connection.sendCommand(command)
        click(RUN_PITCH)
        if (closes) {
            onClose()
            return
        }
        flash = label
        flashAt = System.currentTimeMillis()
    }

    private fun click(pitch: Float) {
        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, CLICK_VOLUME))
    }

    private fun outline(graphics: GuiGraphicsExtractor, x0: Int, y0: Int, x1: Int, y1: Int, colour: Int) {
        graphics.fill(x0, y0, x1, y0 + 1, colour)
        graphics.fill(x0, y1 - 1, x1, y1, colour)
        graphics.fill(x0, y0, x0 + 1, y1, colour)
        graphics.fill(x1 - 1, y0, x1, y1, colour)
    }

    override fun mouseClicked(event: MouseButtonEvent, doubled: Boolean): Boolean {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && hits.click(event.x(), event.y())) {
            return true
        }
        return super.mouseClicked(event, doubled)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (scroll.wheel(scrollY)) {
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (Keybindings.adminKey(event)) {
            onClose()
            return true
        }
        return super.keyPressed(event)
    }

    companion object {
        private var selected = 0
    }
}

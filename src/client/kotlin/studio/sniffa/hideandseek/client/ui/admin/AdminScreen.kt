package studio.sniffa.hideandseek.client.ui.admin

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.level.GameType
import org.lwjgl.glfw.GLFW
import studio.sniffa.hideandseek.client.setup.Keybindings
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.max
import kotlin.math.min

class AdminScreen : Screen(Component.literal("Admin")) {

    private class Hit(val x0: Int, val y0: Int, val x1: Int, val y1: Int, val run: () -> Unit) {
        fun contains(x: Double, y: Double): Boolean = x >= x0 && x < x1 && y >= y0 && y < y1
    }

    private class Row(val name: String, val spectating: Boolean)

    private val openedAt = System.currentTimeMillis()
    private val hits = ArrayList<Hit>()
    private var scroll = 0
    private var maxScroll = 0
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
        if (tab == AdminActions.PLAYERS_TAB) {
            players(graphics, contentLeft, bodyTop + PAD, contentRight, bodyBottom - PAD / 2, mouseX, mouseY, appear)
        } else {
            section(graphics, AdminActions.SECTIONS.first { it.tab == tab }, contentLeft, bodyTop + PAD, contentRight, bodyBottom,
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
            hits += Hit(x0, y, x1, y1) {
                if (selected != index) {
                    selected = index
                    scroll = 0
                    click(TAB_PITCH)
                }
            }
            y = y1 + 1
            if (y + TAB_HEIGHT > bottom) return
        }
    }

    private fun section(
        graphics: GuiGraphicsExtractor, section: AdminActions.Section, left: Int, top: Int, right: Int, bottom: Int,
        mouseX: Int, mouseY: Int, appear: Float,
    ) {
        graphics.text(font, section.title, left, top, Vignette.alpha(Palette.TEXT, appear), false)
        graphics.text(font, section.hint, left, top + font.lineHeight + 3, Vignette.alpha(Palette.MUTED, appear), false)
        val gridTop = top + font.lineHeight * 2 + 10
        val gridBottom = bottom - PAD / 2
        val columns = if (right - left >= THREE_COLUMNS_FROM) 3 else 2
        val tileWidth = (right - left - TILE_GAP * (columns - 1)) / columns
        val rowCount = (section.actions.size + columns - 1) / columns
        val visibleRows = max(1, (gridBottom - gridTop + TILE_GAP) / (TILE_HEIGHT + TILE_GAP))
        maxScroll = max(0, rowCount - visibleRows)
        scroll = scroll.coerceIn(0, maxScroll)
        graphics.enableScissor(left, gridTop, right, gridBottom)
        section.actions.forEachIndexed { index, action ->
            val row = index / columns - scroll
            if (row < 0 || row > visibleRows) return@forEachIndexed
            val x0 = left + (index % columns) * (tileWidth + TILE_GAP)
            val y0 = gridTop + row * (TILE_HEIGHT + TILE_GAP)
            tile(graphics, action, x0, y0, x0 + tileWidth, y0 + TILE_HEIGHT, mouseX, mouseY, appear, gridBottom)
        }
        graphics.disableScissor()
        scrollbar(graphics, right, gridTop, gridBottom, visibleRows, rowCount, appear)
    }

    private fun scrollbar(graphics: GuiGraphicsExtractor, right: Int, top: Int, bottom: Int, visible: Int, total: Int, appear: Float) {
        if (maxScroll <= 0) return
        val track = bottom - top
        val thumb = max(12, track * visible / total)
        val at = top + (track - thumb) * scroll / maxScroll
        graphics.fill(right + 3, at, right + 5, at + thumb, Vignette.alpha(Palette.DETAIL, appear * 0.6f))
    }

    private fun tile(
        graphics: GuiGraphicsExtractor, action: AdminActions.Action, x0: Int, y0: Int, x1: Int, y1: Int,
        mouseX: Int, mouseY: Int, appear: Float, bottom: Int,
    ) {
        val hovered = mouseX in x0 until x1 && mouseY in y0 until y1 && mouseY < bottom
        val accent = if (action.danger) Palette.ERROR else Palette.ACCENT
        graphics.fill(x0, y0, x1, y1, Vignette.alpha(if (hovered) TILE_HOVER else TILE, appear))
        if (hovered) graphics.fill(x0, y0, x0 + 2, y1, Vignette.alpha(accent, appear))
        val titleColour = if (action.danger) Palette.ERROR else Palette.TEXT
        val textLeft = x0 + 8
        val title = fit(action.title, x1 - textLeft - 6)
        if (action.detail.isEmpty()) {
            graphics.text(font, title, textLeft, y0 + (TILE_HEIGHT - font.lineHeight) / 2 + 1, Vignette.alpha(titleColour, appear), false)
        } else {
            graphics.text(font, title, textLeft, y0 + 6, Vignette.alpha(titleColour, appear), false)
            graphics.text(font, fit(action.detail, x1 - textLeft - 6), textLeft, y0 + 7 + font.lineHeight,
                Vignette.alpha(Palette.DETAIL, appear), false)
        }
        hits += Hit(x0, y0, x1, min(y1, bottom)) {
            val target = action.opens
            if (target != null) {
                selected = AdminActions.TABS.indexOf(target).coerceAtLeast(0)
                scroll = 0
                click(TAB_PITCH)
            } else {
                run(action.command, action.title, action.closes)
            }
        }
    }

    private fun players(
        graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int, mouseX: Int, mouseY: Int, appear: Float,
    ) {
        graphics.text(font, "Spieler", left, top, Vignette.alpha(Palette.TEXT, appear), false)
        val running = RoundState.phase == RoundState.Phase.HIDING || RoundState.phase == RoundState.Phase.HUNT
        graphics.text(font, if (running) "Dazuholen macht ihn sofort zum Sucher." else "Sucher startet die Runde.",
            left, top + font.lineHeight + 3, Vignette.alpha(Palette.MUTED, appear), false)
        val listTop = top + font.lineHeight * 2 + 10
        val rows = rows()
        val visible = max(1, (bottom - listTop) / (ROW_HEIGHT + 1))
        maxScroll = max(0, rows.size - visible)
        scroll = scroll.coerceIn(0, maxScroll)
        graphics.enableScissor(left, listTop, right, bottom)
        rows.drop(scroll).take(visible + 1).forEachIndexed { index, row ->
            val y0 = listTop + index * (ROW_HEIGHT + 1)
            val y1 = y0 + ROW_HEIGHT
            val hovered = mouseX in left until right && mouseY in y0 until y1 && mouseY < bottom
            graphics.fill(left, y0, right, y1, Vignette.alpha(if (hovered) TILE_HOVER else TILE, appear))
            val textY = y0 + (ROW_HEIGHT - font.lineHeight) / 2 + 1
            graphics.text(font, row.name, left + 8, textY, Vignette.alpha(if (row.spectating) Palette.DETAIL else Palette.TEXT, appear), false)
            if (row.spectating) {
                graphics.text(font, "zuschauer", left + 14 + font.width(row.name), textY, Vignette.alpha(Palette.MUTED, appear), false)
            }
            var x1 = right - 4
            x1 = if (running) {
                chip(graphics, "Dazuholen", x1, y0, mouseX, mouseY, appear, Palette.ACCENT, bottom) {
                    run("hsround seeker ${row.name}", "${row.name} sucht jetzt mit", false)
                } - 4
            } else {
                chip(graphics, "Sucher", x1, y0, mouseX, mouseY, appear, Palette.ACCENT, bottom) {
                    run("hsround start ${row.name}", "Runde mit ${row.name} als Sucher", true)
                } - 4
            }
            chip(graphics, "TP", x1, y0, mouseX, mouseY, appear, Palette.LABEL, bottom) {
                run("tp ${row.name}", "Zu ${row.name}", true)
            }
        }
        graphics.disableScissor()
        scrollbar(graphics, right, listTop, bottom, visible, rows.size, appear)
    }

    private fun chip(
        graphics: GuiGraphicsExtractor, label: String, right: Int, top: Int, mouseX: Int, mouseY: Int, appear: Float, colour: Int,
        bottom: Int, run: () -> Unit,
    ): Int {
        val width = font.width(label) + 12
        val x0 = right - width
        val y0 = top + 3
        val y1 = top + ROW_HEIGHT - 3
        val hovered = mouseX in x0 until right && mouseY in y0 until y1 && mouseY < bottom
        graphics.fill(x0, y0, right, y1, Vignette.alpha(if (hovered) colour else CHIP, appear))
        graphics.text(font, label, x0 + 6, y0 + (y1 - y0 - font.lineHeight) / 2 + 1,
            Vignette.alpha(if (hovered) CHIP_TEXT_HOVER else colour, appear), false)
        if (y1 <= bottom) hits += Hit(x0, y0, right, y1, run)
        return x0
    }

    private fun rows(): List<Row> {
        val infos = Minecraft.getInstance().connection?.onlinePlayers ?: return emptyList()
        return infos.map { Row(it.profile.name(), it.gameMode == GameType.SPECTATOR) }
            .sortedWith(compareBy<Row> { it.spectating }.thenBy { it.name.lowercase() })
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

    private fun fit(text: String, room: Int): String {
        if (font.width(text) <= room) return text
        var cut = text
        while (cut.isNotEmpty() && font.width("$cut…") > room) cut = cut.dropLast(1)
        return "$cut…"
    }

    private fun outline(graphics: GuiGraphicsExtractor, x0: Int, y0: Int, x1: Int, y1: Int, colour: Int) {
        graphics.fill(x0, y0, x1, y0 + 1, colour)
        graphics.fill(x0, y1 - 1, x1, y1, colour)
        graphics.fill(x0, y0, x0 + 1, y1, colour)
        graphics.fill(x1 - 1, y0, x1, y1, colour)
    }

    private fun smooth(t: Float): Float = t * t * (3f - 2f * t)

    override fun mouseClicked(event: MouseButtonEvent, doubled: Boolean): Boolean {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            hits.lastOrNull { it.contains(event.x(), event.y()) }?.let {
                it.run()
                return true
            }
        }
        return super.mouseClicked(event, doubled)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (scrollY != 0.0 && maxScroll > 0) {
            scroll = (scroll - scrollY.toInt().coerceIn(-1, 1)).coerceIn(0, maxScroll)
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

        private const val TITLE = "ADMIN"
        private const val SUBTITLE = "Hide & Seek"
        private const val HINT = "Klick führt aus · H oder Esc schließt"
        private const val PANEL_WIDTH = 460
        private const val PANEL_HEIGHT = 280
        private const val MARGIN = 16
        private const val HEADER_HEIGHT = 26
        private const val FOOTER_HEIGHT = 20
        private const val SIDEBAR_WIDTH = 96
        private const val PAD = 12
        private const val TAB_HEIGHT = 18
        private const val TILE_HEIGHT = 30
        private const val TILE_GAP = 6
        private const val ROW_HEIGHT = 20
        private const val THREE_COLUMNS_FROM = 330
        private const val APPEAR_MILLIS = 160f
        private const val APPEAR_DROP = 6f
        private const val FLASH_MILLIS = 2200L
        private const val FLASH_HOLD_MILLIS = 1400L
        private const val CLICK_VOLUME = 0.3f
        private const val TAB_PITCH = 1.6f
        private const val RUN_PITCH = 1.2f

        private const val BACKDROP = 0x8C05080C.toInt()
        private const val PANEL = 0xF20F1218.toInt()
        private const val EDGE = 0x1FFFFFFF
        private const val RULE = 0x14FFFFFF
        private const val TAB_CHOSEN = 0x1AFFFFFF
        private const val TAB_HOVER = 0x0DFFFFFF
        private const val TILE = 0x0FFFFFFF
        private const val TILE_HOVER = 0x21FFFFFF
        private const val CHIP = 0x14FFFFFF
        private const val CHIP_TEXT_HOVER = 0xFF0F1218.toInt()
    }
}

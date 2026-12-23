package studio.sniffa.hideandseek.client.ui.title

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.Screens
import net.fabricmc.fabric.api.event.Event
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.ConfirmLinkScreen
import net.minecraft.client.gui.screens.ConnectScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.multiplayer.ServerData
import net.minecraft.client.multiplayer.resolver.ServerAddress
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.theme.Textures
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object TitleScreenSkin {

    private const val EVENT_ADDRESS = "event.sniffa.studio"

    private const val DISCORD = "https://discord.sniffa.studio"

    private const val OPTIONS = "menu.options"
    private const val QUIT = "menu.quit"

    private val REPLAY_BUTTONS = setOf("flashback.open_replays", "replaymod.gui.replayviewer")

    private const val FULL_WIDTH = 240
    private const val GAP = 6
    private const val HALF_WIDTH = (FULL_WIDTH - GAP) / 2
    private const val ROW_HEIGHT = 28
    private const val ROW_GAP = 6
    private const val QUIT_HEIGHT = 20
    private const val NOTE_GAP = 8

    private val EVENT_DAY: LocalDate = LocalDate.of(2026, 12, 27)
    private const val EVENT_GOLD = 0xFFE8B33A.toInt()

    private const val LOCKUP_HEIGHT = 11
    private const val LOCKUP_GAP = 4
    private const val MARGIN = 8


    private val AFTER_OTHER_MODS = HideAndSeek.id("after_other_mods")


    fun install() {
        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_OTHER_MODS)
        ScreenEvents.AFTER_INIT.register(AFTER_OTHER_MODS) { _, screen, _, _ ->
            if (screen !is TitleScreen) return@register
            rebuild(screen)

            ScreenEvents.afterExtract(screen).register { _, graphics, _, _, _ ->
                WinterScene.front(graphics, screen.width, screen.height, Screens.getWidgets(screen))
                note(graphics, screen)
                sign(graphics)
            }
        }
    }

    private fun rebuild(screen: TitleScreen) {
        val buttons = Screens.getWidgets(screen)

        val anchorX = screen.width / 2 - FULL_WIDTH / 2
        val anchorY = WinterScene.buttonsTop(screen.height)
        var options: AbstractWidget? = null
        var quit: AbstractWidget? = null
        val replays = mutableListOf<AbstractWidget>()

        for (widget in buttons) {
            val key = keyOf(widget)
            when (key) {
                OPTIONS -> options = widget
                QUIT -> quit = widget
                in REPLAY_BUTTONS -> replays += widget
            }
            widget.visible = key in REPLAY_BUTTONS
        }

        buttons.add(
            Button.builder(Component.translatable("menu.hideandseek.join_event")) { connect(screen) }
                .bounds(anchorX, anchorY, FULL_WIDTH, ROW_HEIGHT)
                .build()
        )
        place(options, anchorX, anchorY + ROW_HEIGHT + ROW_GAP, HALF_WIDTH, ROW_HEIGHT)
        place(quit, anchorX + FULL_WIDTH / 2 - HALF_WIDTH / 2, quitTop(screen), HALF_WIDTH, QUIT_HEIGHT)
        buttons.add(
            Button.builder(Component.translatable("menu.hideandseek.discord")) {
                ConfirmLinkScreen.confirmLinkNow(screen, DISCORD, true)
            }
                .bounds(anchorX + HALF_WIDTH + GAP, anchorY + ROW_HEIGHT + ROW_GAP, HALF_WIDTH, ROW_HEIGHT)
                .build()
        )

        if (replays.isNotEmpty()) {
            val pinReplays = {
                replays.forEachIndexed { row, widget ->
                    widget.setX(anchorX + FULL_WIDTH + GAP)
                    widget.setY(anchorY + row * (ROW_HEIGHT + ROW_GAP) + (ROW_HEIGHT - widget.height) / 2)
                    widget.visible = true
                }
            }
            pinReplays()
            ScreenEvents.afterTick(screen).register { pinReplays() }
            ScreenEvents.beforeExtract(screen).register { _, _, _, _, _ -> pinReplays() }
        }

    }

    private fun connect(screen: Screen) {
        val client = Minecraft.getInstance()
        val server = ServerData("Sniffa Event", EVENT_ADDRESS, ServerData.Type.OTHER)
        ConnectScreen.startConnecting(
            screen,
            client,
            ServerAddress.parseString(EVENT_ADDRESS),
            server,
            false,
            null,
        )
    }

    private fun quitTop(screen: Screen): Int = WinterScene.buttonsTop(screen.height) + 2 * (ROW_HEIGHT + ROW_GAP)

    private fun note(graphics: GuiGraphicsExtractor, screen: Screen) {
        val days = ChronoUnit.DAYS.between(LocalDate.now(), EVENT_DAY)
        val text = when {
            days < 0 -> return
            days == 0L -> Component.translatable("menu.hideandseek.event_today")
            days == 1L -> Component.translatable("menu.hideandseek.event_tomorrow")
            else -> Component.translatable("menu.hideandseek.event_in_days", days)
        }
        val font = Minecraft.getInstance().font
        graphics.centeredText(font, text, screen.width / 2, quitTop(screen) + QUIT_HEIGHT + NOTE_GAP, EVENT_GOLD)
    }

    private fun place(widget: AbstractWidget?, x: Int, y: Int, width: Int, height: Int) {
        if (widget == null) {
            return
        }
        widget.setX(x)
        widget.setY(y)
        widget.setWidth(width)
        widget.setHeight(height)
        widget.visible = true
    }

    private fun keyOf(widget: AbstractWidget): String? =
        (widget.message.contents as? TranslatableContents)?.key

    private fun sign(graphics: GuiGraphicsExtractor) {
        val markWidth = widthFor(Textures.MARK_SOURCE_WIDTH, Textures.MARK_SOURCE_HEIGHT)
        val wordWidth = widthFor(Textures.WORDMARK_SOURCE_WIDTH, Textures.WORDMARK_SOURCE_HEIGHT)

        val y = graphics.guiHeight() - LOCKUP_HEIGHT - MARGIN - WinterScene.SIGN_LIFT
        val left = graphics.guiWidth() - MARGIN - wordWidth - LOCKUP_GAP - markWidth

        draw(graphics, Textures.SNIFFA, left, y, markWidth,
            Textures.MARK_SOURCE_WIDTH, Textures.MARK_SOURCE_HEIGHT)

        draw(graphics, Textures.SNIFFA_TEXT, left + markWidth + LOCKUP_GAP, y, wordWidth,
            Textures.WORDMARK_SOURCE_WIDTH, Textures.WORDMARK_SOURCE_HEIGHT)
    }

    private fun widthFor(sourceWidth: Int, sourceHeight: Int): Int =
        (LOCKUP_HEIGHT * sourceWidth + sourceHeight / 2) / sourceHeight

    private fun draw(
        graphics: GuiGraphicsExtractor,
        texture: Identifier,
        x: Int,
        y: Int,
        width: Int,
        sourceWidth: Int,
        sourceHeight: Int,
    ) {
        graphics.blit(
            RenderPipelines.GUI_TEXTURED,
            texture,
            x, y,
            0f, 0f,
            width, LOCKUP_HEIGHT,
            sourceWidth, sourceHeight,
            sourceWidth, sourceHeight,
        )
    }
}

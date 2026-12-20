package studio.sniffa.hideandseek.client.ui.admin

import io.wispforest.owo.ui.base.BaseOwoScreen
import io.wispforest.owo.ui.component.LabelComponent
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.ScrollContainer
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.HorizontalAlignment
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.OwoUIAdapter
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import studio.sniffa.hideandseek.client.setup.Keybindings
import studio.sniffa.hideandseek.client.ui.admin.page.ActionPages
import studio.sniffa.hideandseek.client.ui.admin.page.BorderPage
import studio.sniffa.hideandseek.client.ui.admin.page.FlowPage
import studio.sniffa.hideandseek.client.ui.admin.page.PlayersPage
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit
import studio.sniffa.hideandseek.client.ui.admin.widget.Live
import studio.sniffa.hideandseek.client.ui.admin.widget.StatusBar
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.min

class AdminScreen : BaseOwoScreen<FlowLayout>(Component.literal("Admin")) {

    private val screenLive = Live()
    private val pageLive = Live()
    private val runner = Kit.Runner(::run)
    private val screenKit = Kit(screenLive, runner)
    private val pageKit = Kit(pageLive, runner)
    private val tabs = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content())
    private val content = UIContainers.verticalFlow(Sizing.fill(100), Sizing.fill(100))
    private lateinit var footer: LabelComponent
    private var flashAt = 0L
    private var ticks = 0

    override fun createAdapter(): OwoUIAdapter<FlowLayout> = OwoUIAdapter.create(this, UIContainers::verticalFlow)

    override fun build(root: FlowLayout) {
        screenLive.clear()
        val panelWidth = min(AdminStyle.PANEL_WIDTH, width - AdminStyle.MARGIN * 2)
        val panelHeight = min(AdminStyle.PANEL_HEIGHT, height - AdminStyle.MARGIN * 2)
        footer = screenKit.text(AdminStyle.HINT, Palette.MUTED)
        root.apply {
            surface(Surface.flat(AdminStyle.BACKDROP))
            alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER)
            child(UIContainers.verticalFlow(Sizing.fixed(panelWidth), Sizing.fixed(panelHeight)).apply {
                surface(Surface.flat(AdminStyle.PANEL).and(Surface.outline(AdminStyle.EDGE)))
                child(header())
                child(rule())
                child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.expand(100)).apply {
                    child(UIContainers.verticalFlow(Sizing.fixed(AdminStyle.SIDEBAR_WIDTH), Sizing.fill(100)).apply {
                        surface(Surface.flat(AdminStyle.SIDEBAR))
                        padding(Insets.top(6))
                        child(tabs)
                    })
                    child(UIContainers.verticalFlow(Sizing.fixed(1), Sizing.fill(100)).apply { surface(Surface.flat(AdminStyle.RULE)) })
                    child(UIContainers.verticalFlow(Sizing.expand(100), Sizing.fill(100)).apply {
                        padding(Insets.of(AdminStyle.PAD, 4, AdminStyle.PAD, 4))
                        child(content)
                    })
                })
                child(rule())
                child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(18)).apply {
                    padding(Insets.horizontal(AdminStyle.PAD))
                    verticalAlignment(VerticalAlignment.CENTER)
                    child(footer)
                })
            })
        }
        drawTabs()
        show(PAGES[selected])
    }

    private fun header(): FlowLayout = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
        padding(Insets.of(8, 7, AdminStyle.PAD, AdminStyle.PAD))
        gap(6)
        child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(6)
            verticalAlignment(VerticalAlignment.CENTER)
            child(UIContainers.horizontalFlow(Sizing.fixed(5), Sizing.fixed(5)).apply { surface(Surface.flat(Palette.BRAND)) })
            child(screenKit.text(AdminStyle.TITLE, Palette.TEXT))
            child(screenKit.text(AdminStyle.SUBTITLE, Palette.MUTED))
        })
        child(StatusBar(screenKit).build())
    }

    private fun rule(): FlowLayout =
        UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(1)).apply { surface(Surface.flat(AdminStyle.RULE)) }

    private fun drawTabs() {
        tabs.clearChildren()
        PAGES.forEachIndexed { index, page ->
            val chosen = index == selected
            val tab = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(AdminStyle.TAB_HEIGHT))
            tab.apply {
                padding(Insets.left(if (chosen) 8 else 10))
                verticalAlignment(VerticalAlignment.CENTER)
                surface(Surface.flat(if (chosen) AdminStyle.TAB_CHOSEN else 0))
                cursorStyle(CursorStyle.HAND)
                if (chosen) child(UIContainers.horizontalFlow(Sizing.fixed(2), Sizing.fixed(AdminStyle.TAB_HEIGHT)).apply {
                    surface(Surface.flat(Palette.BRAND))
                    margins(Insets.right(6))
                })
                child(screenKit.text(page, if (chosen) Palette.TEXT else Palette.DETAIL))
                if (!chosen) {
                    mouseEnter().subscribe { tab.surface(Surface.flat(AdminStyle.TAB_HOVER)) }
                    mouseLeave().subscribe { tab.surface(Surface.flat(0)) }
                }
                mouseDown().subscribe { _, _ ->
                    screenLive.later { open(page) }
                    true
                }
            }
            tabs.child(tab)
        }
    }

    private fun open(page: String) {
        val index = PAGES.indexOf(page)
        if (index < 0 || index == selected) return
        selected = index
        click(TAB_PITCH)
        drawTabs()
        show(page)
    }

    private fun show(page: String) {
        pageLive.clear()
        val body = when (page) {
            PlayersPage.TITLE -> PlayersPage(pageKit).build()
            BorderPage.TITLE -> BorderPage(pageKit).build()
            ActionPages.ROUND -> ActionPages.round(pageKit)
            ActionPages.EXTRAS -> ActionPages.extras(pageKit)
            ActionPages.SETUP -> ActionPages.setup(pageKit)
            else -> FlowPage(pageKit) { screenLive.later { open(it) } }.build()
        }
        content.clearChildren()
        content.child(UIContainers.verticalScroll(Sizing.fill(100), Sizing.fill(100), body).apply {
            scrollbar(ScrollContainer.Scrollbar.flat(Color.ofArgb(AdminStyle.TILE_HOVER)))
            scrollbarThiccness(3)
        })
    }

    private fun run(command: String, label: String, closes: Boolean) {
        val player = Minecraft.getInstance().player ?: return
        player.connection.sendCommand(command)
        click(RUN_PITCH)
        if (closes) {
            onClose()
            return
        }
        footer.text(Component.literal("✔ $label"))
        footer.color(Color.ofArgb(Palette.BRAND))
        flashAt = System.currentTimeMillis()
    }

    override fun tick() {
        super.tick()
        screenLive.flush()
        pageLive.flush()
        if (flashAt != 0L && System.currentTimeMillis() - flashAt > AdminStyle.FLASH_MILLIS) {
            flashAt = 0L
            footer.text(Component.literal(AdminStyle.HINT))
            footer.color(Color.ofArgb(Palette.MUTED))
        }
        if (++ticks % AdminStyle.REFRESH_TICKS == 0) {
            screenLive.tick()
            pageLive.tick()
        }
    }

    private fun click(pitch: Float) {
        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, CLICK_VOLUME))
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (Keybindings.adminKey(event)) {
            onClose()
            return true
        }
        return super.keyPressed(event)
    }

    override fun isPauseScreen(): Boolean = false

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) = Unit

    private companion object {
        val PAGES = listOf("Ablauf", ActionPages.ROUND, BorderPage.TITLE, PlayersPage.TITLE, ActionPages.EXTRAS, ActionPages.SETUP)
        var selected = 0
        const val CLICK_VOLUME = 0.3f
        const val TAB_PITCH = 1.6f
        const val RUN_PITCH = 1.2f
    }
}

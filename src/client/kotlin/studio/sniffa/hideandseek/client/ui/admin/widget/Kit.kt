package studio.sniffa.hideandseek.client.ui.admin.widget

import io.wispforest.owo.ui.component.LabelComponent
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.HorizontalAlignment
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.theme.Palette

class Kit(val live: Live, private val runner: Runner) {

    fun interface Runner {
        fun run(command: String, label: String, closes: Boolean)
    }

    enum class Tone { PRIMARY, NORMAL, DANGER, QUIET }

    class Action(
        val title: String,
        val detail: String,
        val command: String = "",
        val tone: Tone = Tone.NORMAL,
        val closes: Boolean = false,
        val press: (() -> Unit)? = null,
    )

    fun run(command: String, label: String, closes: Boolean = false) = runner.run(command, label, closes)

    fun text(value: String, colour: Int): LabelComponent =
        UIComponents.label(Component.literal(value)).apply {
            color(Color.ofArgb(colour))
            shadow(false)
        }

    fun heading(title: String, hint: String = ""): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(3)
            child(text(title, Palette.TEXT))
            if (hint.isNotEmpty()) child(text(hint, Palette.MUTED))
        }

    fun page(): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(AdminStyle.CARD_GAP)
            padding(Insets.of(0, 0, 0, 6))
        }

    fun card(): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(8)
            padding(Insets.of(AdminStyle.CARD_PAD))
            surface(Surface.flat(AdminStyle.CARD))
        }

    fun section(title: String, hint: String, actions: List<Action>, columns: Int = 3): FlowLayout =
        card().apply {
            child(heading(title, hint))
            child(grid(actions, if (narrow()) minOf(columns, 2) else columns))
        }

    fun narrow(): Boolean = Minecraft.getInstance().window.guiScaledWidth < AdminStyle.NARROW_WIDTH

    fun grid(actions: List<Action>, columns: Int): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(AdminStyle.GAP)
            actions.chunked(columns).forEach { chunk ->
                child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
                    gap(AdminStyle.GAP)
                    repeat(columns) { index ->
                        val share = Sizing.expand(100 * (index + 1) / columns - 100 * index / columns)
                        val action = chunk.getOrNull(index)
                        child(if (action != null) button(action, share) else UIContainers.horizontalFlow(share, Sizing.fixed(1)))
                    }
                })
            }
        }

    fun rule(): FlowLayout =
        UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(1)).apply { surface(Surface.flat(AdminStyle.RULE)) }

    private class Look(val fill: Int, val hover: Int, val text: Int)

    private fun look(tone: Tone): Look = when (tone) {
        Tone.PRIMARY -> Look(Palette.BRAND, AdminStyle.PRIMARY_HOVER, AdminStyle.PRIMARY_TEXT)
        Tone.NORMAL -> Look(AdminStyle.BUTTON, AdminStyle.BUTTON_HOVER, Palette.TEXT)
        Tone.QUIET -> Look(AdminStyle.QUIET, AdminStyle.BUTTON_HOVER, Palette.LABEL)
        Tone.DANGER -> Look(AdminStyle.DANGER, AdminStyle.DANGER_HOVER, AdminStyle.DANGER_TEXT)
    }

    fun button(action: Action, width: Sizing): FlowLayout {
        val danger = action.tone == Tone.DANGER
        val look = look(action.tone)
        val label = text(action.title, look.text)
        val box = UIContainers.horizontalFlow(width, Sizing.fixed(AdminStyle.BUTTON_HEIGHT))
        var armedAt = 0L
        var over = false

        fun paint() {
            val armed = armedAt != 0L
            box.surface(Surface.flat(if (armed) Palette.ERROR else if (over) look.hover else look.fill))
            label.text(Component.literal(if (armed) CONFIRM else action.title))
            label.color(Color.ofArgb(if (armed) Palette.TEXT else look.text))
            if (armed || action.detail.isEmpty()) {
                box.tooltip(null as List<ClientTooltipComponent>?)
            } else {
                box.tooltip(Component.literal(action.detail))
            }
        }

        box.apply {
            padding(Insets.horizontal(AdminStyle.BUTTON_PAD))
            horizontalAlignment(HorizontalAlignment.CENTER)
            verticalAlignment(VerticalAlignment.CENTER)
            cursorStyle(CursorStyle.HAND)
            child(label)
            mouseEnter().subscribe {
                over = true
                paint()
            }
            mouseLeave().subscribe {
                over = false
                paint()
            }
            mouseDown().subscribe { _, _ ->
                val now = System.currentTimeMillis()
                if (danger && now - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = now
                    paint()
                    return@subscribe true
                }
                armedAt = 0L
                paint()
                live.later { action.press?.invoke() ?: run(action.command, action.title, action.closes) }
                true
            }
        }
        paint()
        if (danger) {
            live.add {
                if (armedAt != 0L && System.currentTimeMillis() - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = 0L
                    paint()
                }
            }
        }
        return box
    }

    fun small(title: String, tone: Tone = Tone.NORMAL, width: Sizing = Sizing.content(), press: () -> Unit): FlowLayout =
        button(Action(title, "", tone = tone, press = press), width)

    fun choice(options: List<String>, chosen: Int, pick: (Int) -> Unit): FlowLayout =
        UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).apply {
            gap(10)
            options.forEachIndexed { index, option ->
                val on = index == chosen
                val label = text(option, if (on) Palette.TEXT else Palette.DETAIL)
                child(UIContainers.verticalFlow(Sizing.content(), Sizing.content()).apply {
                    gap(2)
                    cursorStyle(CursorStyle.HAND)
                    child(label)
                    child(UIContainers.horizontalFlow(Sizing.fixed(Minecraft.getInstance().font.width(option)), Sizing.fixed(1)).apply {
                        surface(Surface.flat(if (on) Palette.BRAND else 0))
                    })
                    if (!on) {
                        mouseEnter().subscribe { label.color(Color.ofArgb(Palette.LABEL)) }
                        mouseLeave().subscribe { label.color(Color.ofArgb(Palette.DETAIL)) }
                    }
                    mouseDown().subscribe { _, _ ->
                        live.later { pick(index) }
                        true
                    }
                })
            }
        }

    private companion object {
        const val CONFIRM = "Sicher?"
    }
}

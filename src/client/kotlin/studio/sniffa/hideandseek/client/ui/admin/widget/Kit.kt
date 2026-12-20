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
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.theme.Palette

class Kit(val live: Live, private val runner: Runner) {

    fun interface Runner {
        fun run(command: String, label: String, closes: Boolean)
    }

    enum class Tone { NORMAL, DANGER, QUIET }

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
            gap(14)
            padding(Insets.of(2, 6, 0, 8))
        }

    fun section(title: String, hint: String, actions: List<Action>, columns: Int = 3): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(7)
            child(heading(title, hint))
            child(grid(actions, columns))
        }

    fun grid(actions: List<Action>, columns: Int): FlowLayout {
        val share = Sizing.fill((100 - 2 * (columns - 1)) / columns)
        return UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(AdminStyle.GAP)
            actions.chunked(columns).forEach { chunk ->
                child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
                    gap(AdminStyle.GAP)
                    chunk.forEach { child(button(it, share)) }
                })
            }
        }
    }

    fun rule(): FlowLayout =
        UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(1)).apply { surface(Surface.flat(AdminStyle.RULE)) }

    fun button(action: Action, width: Sizing): FlowLayout {
        val danger = action.tone == Tone.DANGER
        val label = text(action.title, when (action.tone) {
            Tone.DANGER -> Palette.ERROR
            Tone.QUIET -> Palette.DETAIL
            Tone.NORMAL -> Palette.TEXT
        })
        val outline = if (danger) AdminStyle.DANGER_OUTLINE else AdminStyle.OUTLINE
        val hover = if (danger) AdminStyle.DANGER_HOVER else AdminStyle.HOVER
        var armedAt = 0L
        val box = UIContainers.horizontalFlow(width, Sizing.fixed(AdminStyle.BUTTON_HEIGHT))
        box.apply {
            padding(Insets.horizontal(8))
            horizontalAlignment(HorizontalAlignment.CENTER)
            verticalAlignment(VerticalAlignment.CENTER)
            surface(Surface.outline(outline))
            cursorStyle(CursorStyle.HAND)
            if (action.detail.isNotEmpty()) tooltip(Component.literal(action.detail))
            child(label)
            mouseEnter().subscribe { box.surface(Surface.flat(hover).and(Surface.outline(outline))) }
            mouseLeave().subscribe { box.surface(Surface.outline(outline)) }
            mouseDown().subscribe { _, _ ->
                val now = System.currentTimeMillis()
                if (danger && now - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = now
                    label.text(Component.literal("Sicher?"))
                    return@subscribe true
                }
                armedAt = 0L
                label.text(Component.literal(action.title))
                live.later { action.press?.invoke() ?: run(action.command, action.title, action.closes) }
                true
            }
        }
        if (danger) {
            live.add {
                if (armedAt != 0L && System.currentTimeMillis() - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = 0L
                    label.text(Component.literal(action.title))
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
}

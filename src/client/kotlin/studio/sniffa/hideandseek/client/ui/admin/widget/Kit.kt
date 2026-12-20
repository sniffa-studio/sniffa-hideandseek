package studio.sniffa.hideandseek.client.ui.admin.widget

import io.wispforest.owo.ui.component.LabelComponent
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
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
            margins(Insets.top(2))
            child(text(title.uppercase(), Palette.BRAND))
            if (hint.isNotEmpty()) child(text(hint, Palette.MUTED))
        }

    fun page(): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(AdminStyle.PAD)
            padding(Insets.of(0, 0, 0, 6))
        }

    fun section(title: String, hint: String, actions: List<Action>, columns: Int = 3): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(5)
            child(heading(title, hint))
            child(grid(actions.map { tile(it) }, columns))
        }

    fun grid(tiles: List<FlowLayout>, columns: Int): FlowLayout =
        UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(AdminStyle.GAP)
            tiles.chunked(columns).forEach { chunk ->
                child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
                    gap(AdminStyle.GAP)
                    chunk.forEach { child(it) }
                    repeat(columns - chunk.size) {
                        child(UIContainers.horizontalFlow(Sizing.expand(100), Sizing.fixed(AdminStyle.TILE_HEIGHT)))
                    }
                })
            }
        }

    fun tile(action: Action): FlowLayout {
        val title = text(action.title, when (action.tone) {
            Tone.DANGER -> Palette.ERROR
            Tone.QUIET -> Palette.DETAIL
            Tone.NORMAL -> Palette.TEXT
        })
        val detail = text(action.detail, Palette.DETAIL)
        var armedAt = 0L
        val box = UIContainers.verticalFlow(Sizing.expand(100), Sizing.fixed(AdminStyle.TILE_HEIGHT))
        box.apply {
            gap(2)
            padding(Insets.of(5, 0, 8, 4))
            surface(Surface.flat(AdminStyle.TILE))
            cursorStyle(CursorStyle.HAND)
            child(title)
            if (action.detail.isNotEmpty()) child(detail)
            mouseEnter().subscribe {
                box.surface(Surface.flat(if (action.tone == Tone.DANGER) AdminStyle.DANGER_HOVER else AdminStyle.TILE_HOVER))
            }
            mouseLeave().subscribe { box.surface(Surface.flat(AdminStyle.TILE)) }
            mouseDown().subscribe { _, _ ->
                val now = System.currentTimeMillis()
                if (action.tone == Tone.DANGER && now - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = now
                    detail.text(Component.literal("Nochmal klicken"))
                    detail.color(Color.ofArgb(Palette.ERROR))
                    if (action.detail.isEmpty()) box.child(detail)
                    return@subscribe true
                }
                armedAt = 0L
                live.later { action.press?.invoke() ?: run(action.command, action.title, action.closes) }
                true
            }
        }
        if (action.tone == Tone.DANGER) {
            live.add {
                if (armedAt != 0L && System.currentTimeMillis() - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = 0L
                    detail.text(Component.literal(action.detail))
                    detail.color(Color.ofArgb(Palette.DETAIL))
                }
            }
        }
        return box
    }

    fun chip(value: String, colour: Int, filled: Boolean = false, press: (() -> Unit)? = null): FlowLayout {
        val label = text(value, if (filled) AdminStyle.ON_GREEN else colour)
        val box = UIContainers.horizontalFlow(Sizing.content(), Sizing.fixed(14))
        return box.apply {
            padding(Insets.of(3, 0, 6, 6))
            surface(Surface.flat(if (filled) colour else AdminStyle.CHIP))
            verticalAlignment(VerticalAlignment.CENTER)
            child(label)
            if (press != null) {
                cursorStyle(CursorStyle.HAND)
                mouseEnter().subscribe { if (!filled) box.surface(Surface.flat(AdminStyle.TILE_HOVER)) }
                mouseLeave().subscribe { if (!filled) box.surface(Surface.flat(AdminStyle.CHIP)) }
                mouseDown().subscribe { _, _ ->
                    live.later(press)
                    true
                }
            }
        }
    }
}

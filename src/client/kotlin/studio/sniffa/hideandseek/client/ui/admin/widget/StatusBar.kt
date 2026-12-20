package studio.sniffa.hideandseek.client.ui.admin.widget

import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Sizing
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.admin.AdminState
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.roundToInt

class StatusBar(private val kit: Kit) {

    private data class Item(val text: String, val colour: Int = Palette.DETAIL)

    fun build(): FlowLayout {
        val line = UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).apply { gap(0) }
        var shown = emptyList<Item>()
        kit.live.add {
            val items = items()
            if (items != shown) {
                shown = items
                line.clearChildren()
                items.forEachIndexed { index, item ->
                    if (index > 0) line.child(kit.text("  ·  ", Palette.ICON_COOLING))
                    line.child(kit.text(item.text, item.colour))
                }
            }
        }
        return line
    }

    private fun items(): List<Item> = buildList {
        add(round())
        val state = AdminState.latest
        if (state == null) {
            add(Item("warte auf Server"))
        } else {
            add(Item("${state.admitted}/${state.seats} dabei"))
            add(Item(if (state.gateOpen) "Gate offen" else "Gate zu"))
            add(if (state.market || RoundState.running) Item(if (state.market) "Markt an" else "Markt aus")
                else Item("Markt aus", Palette.WARNING))
            if (state.preview) add(Item("Vorschau an", Palette.WARNING))
            add(when {
                state.preset.isEmpty() -> Item("kein Preset", Palette.WARNING)
                state.presetChanged -> Item("${state.preset} geändert", Palette.WARNING)
                else -> Item(state.preset)
            })
        }
        BorderZone.current()?.let { ring ->
            val radius = ring.radius.roundToInt()
            val target = BorderZone.target()?.roundToInt() ?: radius
            add(when (BorderZone.motion()) {
                BorderZone.Motion.SHRINKING -> Item("Border $radius → $target", Palette.ERROR)
                BorderZone.Motion.GROWING -> Item("Border $radius → $target")
                BorderZone.Motion.STATIONARY -> Item("Border $radius")
            })
        }
    }

    private fun round(): Item = when (RoundState.phase) {
        RoundState.Phase.IDLE -> Item("keine Runde")
        RoundState.Phase.ENDED -> Item("Runde vorbei")
        else -> when (RoundState.clock) {
            RoundState.Clock.HIDING -> Item("Verstecken ${clock(RoundState.clockSeconds)}", Palette.TEXT)
            RoundState.Clock.HUNT -> Item("Jagd ${clock(RoundState.clockSeconds)}", Palette.TEXT)
            RoundState.Clock.PAUSED -> Item("Pause", Palette.WARNING)
        }
    }

    private fun clock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
}

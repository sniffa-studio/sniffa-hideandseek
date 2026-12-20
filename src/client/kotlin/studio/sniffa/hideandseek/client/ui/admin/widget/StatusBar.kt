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

    private data class Item(val text: String, val colour: Int, val filled: Boolean = false)

    fun build(): FlowLayout {
        val bar = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply { gap(4) }
        var shown = emptyList<Item>()
        kit.live.add {
            val items = items()
            if (items != shown) {
                shown = items
                bar.clearChildren()
                items.forEach { bar.child(kit.chip(it.text, it.colour, it.filled)) }
            }
        }
        return bar
    }

    private fun items(): List<Item> = buildList {
        add(round())
        val state = AdminState.latest
        if (state == null) {
            add(Item("Server-Status fehlt", Palette.WARNING))
        } else {
            add(Item("${state.admitted} / ${state.seats} dabei", Palette.LABEL))
            add(if (state.gateOpen) Item("Gate offen", Palette.BRAND) else Item("Gate zu", Palette.MUTED))
            add(when {
                state.market -> Item("Markt an", Palette.BRAND)
                RoundState.running -> Item("Markt aus", Palette.MUTED)
                else -> Item("Markt aus", Palette.WARNING)
            })
            if (state.preview) add(Item("Vorschau an", Palette.WARNING, filled = true))
            add(when {
                state.preset.isEmpty() -> Item("kein Preset", Palette.WARNING)
                state.presetChanged -> Item("${state.preset} · geändert", Palette.WARNING)
                else -> Item(state.preset, Palette.LABEL)
            })
        }
        BorderZone.current()?.let { ring ->
            val radius = ring.radius.roundToInt()
            val target = BorderZone.target()?.roundToInt() ?: radius
            add(when (BorderZone.motion()) {
                BorderZone.Motion.SHRINKING -> Item("Border $radius → $target", Palette.ERROR)
                BorderZone.Motion.GROWING -> Item("Border $radius → $target", Palette.BRAND)
                BorderZone.Motion.STATIONARY -> Item("Border $radius", Palette.LABEL)
            })
        }
    }

    private fun round(): Item = when (RoundState.phase) {
        RoundState.Phase.IDLE -> Item("Keine Runde", Palette.MUTED)
        RoundState.Phase.ENDED -> Item("Runde vorbei", Palette.MUTED)
        else -> when (RoundState.clock) {
            RoundState.Clock.HIDING -> Item("● Verstecken ${clock(RoundState.clockSeconds)}", Palette.BRAND)
            RoundState.Clock.HUNT -> Item("● Jagd ${clock(RoundState.clockSeconds)}", Palette.ERROR)
            RoundState.Clock.PAUSED -> Item("● Pause", Palette.WARNING)
        }
    }

    private fun clock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
}

package studio.sniffa.hideandseek.client.ui.admin.widget

import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.VerticalAlignment
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.admin.AdminState
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.roundToInt

class StatusBar(private val kit: Kit) {

    private data class Item(val label: String, val value: String, val colour: Int = Palette.TEXT)

    fun build(): FlowLayout {
        val line = UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).apply {
            gap(if (kit.narrow()) NARROW_GAP else GAP)
            verticalAlignment(VerticalAlignment.CENTER)
        }
        var shown = emptyList<Item>()
        kit.live.add {
            val items = items()
            if (items != shown) {
                shown = items
                line.clearChildren()
                items.forEach { line.child(cell(it)) }
            }
        }
        return line
    }

    private fun cell(item: Item): FlowLayout =
        UIContainers.verticalFlow(Sizing.content(), Sizing.content()).apply {
            gap(3)
            child(kit.text(item.label, Palette.MUTED))
            child(kit.text(item.value, item.colour))
        }

    private fun items(): List<Item> = buildList {
        add(round())
        val state = AdminState.latest
        if (state == null) {
            add(Item("Server", "warte …", Palette.WARNING))
        } else {
            add(Item("Dabei", "${state.admitted}/${state.seats}"))
            add(Item("Gate", if (state.gateOpen) "offen" else "zu"))
            add(Item("Markt", if (state.market) "an" else "aus", if (state.market || RoundState.running) Palette.TEXT else Palette.WARNING))
            if (state.preview) add(Item("Vorschau", "an", Palette.WARNING))
            add(when {
                state.preset.isEmpty() -> Item("Preset", "keins", Palette.WARNING)
                state.presetChanged -> Item("Preset geändert", state.preset, Palette.WARNING)
                else -> Item("Preset", state.preset)
            })
        }
        BorderZone.current()?.let { ring ->
            val radius = ring.radius.roundToInt()
            val target = BorderZone.target()?.roundToInt() ?: radius
            add(when (BorderZone.motion()) {
                BorderZone.Motion.SHRINKING -> Item("Border", "$radius → $target", AdminStyle.DANGER_TEXT)
                BorderZone.Motion.GROWING -> Item("Border", "$radius → $target")
                BorderZone.Motion.STATIONARY -> Item("Border", "$radius")
            })
        }
    }

    private fun round(): Item = when (RoundState.phase) {
        RoundState.Phase.IDLE -> Item("Runde", "keine")
        RoundState.Phase.ENDED -> Item("Runde", "vorbei")
        else -> when (RoundState.clock) {
            RoundState.Clock.HIDING -> Item("Verstecken", clock(RoundState.clockSeconds), Palette.BRAND)
            RoundState.Clock.HUNT -> Item("Jagd", clock(RoundState.clockSeconds), Palette.BRAND)
            RoundState.Clock.PAUSED -> Item("Runde", "Pause", Palette.WARNING)
        }
    }

    private fun clock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

    private companion object {
        const val GAP = 16
        const val NARROW_GAP = 8
    }
}

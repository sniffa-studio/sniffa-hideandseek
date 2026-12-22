package studio.sniffa.hideandseek.client.ui.admin.page

import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.client.Minecraft
import net.minecraft.world.level.GameType
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit
import studio.sniffa.hideandseek.client.ui.theme.Palette

class PlayersPage(private val kit: Kit) {

    private data class Row(val name: String, val spectating: Boolean)

    fun build(): FlowLayout {
        val hint = kit.text("", Palette.MUTED)
        val list = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content())
        var shown: Pair<Boolean, List<Row>>? = null
        kit.live.add {
            val running = RoundState.running
            val rows = rows()
            if (shown != running to rows) {
                shown = running to rows
                hint.text(net.minecraft.network.chat.Component.literal(
                    if (running) "Dazuholen macht ihn sofort zum Sucher." else "Sucher startet die Runde mit ihm."))
                list.clearChildren()
                list.child(kit.rule())
                rows.forEach {
                    list.child(row(it, running))
                    list.child(kit.rule())
                }
                if (rows.isEmpty()) list.child(kit.text("Niemand online.", Palette.DETAIL))
            }
        }
        return kit.page().apply {
            child(UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
                gap(3)
                child(kit.text(TITLE, Palette.TEXT))
                child(hint)
            })
            child(list)
        }
    }

    private fun row(row: Row, running: Boolean): FlowLayout =
        UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(AdminStyle.ROW_HEIGHT + 2)).apply {
            padding(Insets.horizontal(2))
            gap(4)
            verticalAlignment(VerticalAlignment.CENTER)
            child(UIContainers.horizontalFlow(Sizing.expand(100), Sizing.content()).apply {
                gap(6)
                child(kit.text(row.name, if (row.spectating) Palette.DETAIL else Palette.TEXT))
                if (row.spectating) child(kit.text("zuschauer", Palette.MUTED))
            })
            if (running) {
                child(kit.small("Dazuholen") { kit.run("hsround seeker ${row.name}", "${row.name} sucht mit") })
            } else {
                child(kit.small("Sucher") { kit.run("hsround start ${row.name}", "Runde mit ${row.name} als Sucher", true) })
            }
            child(kit.small("Regie", Kit.Tone.QUIET) { kit.run("hsregie add ${row.name}", "${row.name} ist Regie") })
            child(kit.small("Mikro", Kit.Tone.QUIET) { kit.run("hsvoice mute ${row.name}", "Mikro von ${row.name} umgeschaltet") })
            child(kit.small("TP", Kit.Tone.QUIET) { kit.run("tp ${row.name}", "Zu ${row.name}", true) })
        }

    private fun rows(): List<Row> {
        val infos = Minecraft.getInstance().connection?.onlinePlayers ?: return emptyList()
        return infos.map { Row(it.profile.name(), it.gameMode == GameType.SPECTATOR) }
            .sortedWith(compareBy<Row> { it.spectating }.thenBy { it.name.lowercase() })
    }

    companion object {
        const val TITLE = "Spieler"
    }
}

package studio.sniffa.hideandseek.client.ui.admin.page

import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.admin.AdminState
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit
import studio.sniffa.hideandseek.client.ui.theme.Palette

class FlowPage(private val kit: Kit, private val open: (String) -> Unit) {

    private enum class Mark(val symbol: String, val colour: Int) {
        DONE("✔", Palette.BRAND), OPEN("○", Palette.MUTED), WARN("!", Palette.WARNING), NEXT("→", Palette.LABEL)
    }

    private class Step(
        val title: String,
        val detail: String,
        val button: String,
        val danger: Boolean = false,
        val mark: () -> Mark,
        val press: () -> Unit,
    )

    fun build(): FlowLayout = kit.page().apply {
        child(kit.heading("Event-Abend", "Von oben nach unten. Häkchen kommen live vom Server."))
        child(UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(AdminStyle.GAP)
            steps().forEachIndexed { index, step -> child(row(index + 1, step)) }
        })
    }

    private fun steps(): List<Step> {
        val state = { AdminState.latest }
        return listOf(
            Step("Event-Preset laden", "Besetzung, Map, Zeiten, Gate", "Laden", mark = {
                val s = state()
                when {
                    s == null -> Mark.OPEN
                    s.preset == "event" && !s.presetChanged -> Mark.DONE
                    s.preset == "event" -> Mark.WARN
                    else -> Mark.OPEN
                }
            }, press = { kit.run("hspreset load event confirm", "Event-Preset geladen") }),
            Step("Vorschau aus", "sonst gibt es kein Intro", "Aus", mark = {
                if (state()?.preview == false) Mark.DONE else Mark.WARN
            }, press = { kit.run("hspreview aus", "Vorschau aus") }),
            Step("Markt an", "alle warten am Markt, Radius 80", "An", mark = {
                if (state()?.market == true) Mark.DONE else Mark.OPEN
            }, press = { kit.run("hsmarkt an 80", "Markt an") }),
            Step("Gate öffnen", "Spieler dürfen rein", "Öffnen", mark = {
                if (state()?.gateOpen == true || RoundState.running) Mark.DONE else Mark.OPEN
            }, press = { kit.run("hsgate open", "Gate offen") }),
            Step("Sucher wählen und starten", "unter Spieler", "Spieler →", mark = {
                if (RoundState.running) Mark.DONE else Mark.OPEN
            }, press = { open(PlayersPage.TITLE) }),
            Step("Gate schließen", "nur wer drin war", "Schließen", mark = {
                when {
                    !RoundState.running -> Mark.OPEN
                    state()?.gateOpen == false -> Mark.DONE
                    else -> Mark.OPEN
                }
            }, press = { kit.run("hsgate close", "Gate zu") }),
            Step("Border steuern", "kleiner machen, wenn es zäh wird", "Border →", mark = { Mark.NEXT },
                press = { open(BorderPage.TITLE) }),
            Step("Runde beenden", "danach Siegerehrung und Abspann", "Beenden", danger = true, mark = {
                if (RoundState.phase == RoundState.Phase.ENDED) Mark.DONE else Mark.OPEN
            }, press = { kit.run("hsround stop", "Runde beendet") }),
        )
    }

    private fun row(number: Int, step: Step): FlowLayout {
        val mark = kit.text("", Palette.MUTED)
        val row = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(AdminStyle.TILE_HEIGHT))
        kit.live.add {
            val now = step.mark()
            mark.text(Component.literal(now.symbol))
            mark.color(Color.ofArgb(now.colour))
            row.surface(Surface.flat(if (now == Mark.DONE) AdminStyle.DONE_ROW else AdminStyle.TILE))
        }
        return row.apply {
            padding(Insets.of(0, 0, 8, 5))
            gap(8)
            verticalAlignment(VerticalAlignment.CENTER)
            child(UIContainers.horizontalFlow(Sizing.fixed(10), Sizing.content()).apply { child(mark) })
            child(kit.text("$number", Palette.MUTED))
            child(UIContainers.verticalFlow(Sizing.expand(100), Sizing.content()).apply {
                gap(2)
                child(kit.text(step.title, Palette.TEXT))
                child(kit.text(step.detail, Palette.DETAIL))
            })
            child(confirmChip(step))
        }
    }

    private fun confirmChip(step: Step): FlowLayout {
        var armedAt = 0L
        val holder = UIContainers.horizontalFlow(Sizing.content(), Sizing.content())
        fun draw(armed: Boolean) {
            holder.clearChildren()
            holder.child(kit.chip(if (armed) "Sicher?" else step.button, if (step.danger) Palette.ERROR else Palette.BRAND, filled = armed) {
                val now = System.currentTimeMillis()
                if (step.danger && now - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = now
                    kit.live.later { draw(true) }
                } else {
                    armedAt = 0L
                    kit.live.later {
                        draw(false)
                        step.press()
                    }
                }
            })
        }
        draw(false)
        if (step.danger) {
            kit.live.add {
                if (armedAt != 0L && System.currentTimeMillis() - armedAt > AdminStyle.CONFIRM_MILLIS) {
                    armedAt = 0L
                    draw(false)
                }
            }
        }
        return holder
    }
}

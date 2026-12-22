package studio.sniffa.hideandseek.client.ui.admin.page

import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.HorizontalAlignment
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

    private enum class Mark(val word: String, val colour: Int, val fill: Int) {
        DONE("erledigt", Palette.BRAND, AdminStyle.DONE),
        OPEN("", Palette.LABEL, AdminStyle.BUTTON),
        WARN("prüfen", Palette.WARNING, AdminStyle.WARN)
    }

    private class Step(
        val title: String,
        val button: String,
        val danger: Boolean = false,
        val mark: () -> Mark,
        val press: () -> Unit,
    )

    fun build(): FlowLayout = kit.page().apply {
        val steps = steps()
        child(kit.card().apply {
            child(kit.heading("Event-Abend", "Von oben nach unten. Der Stand kommt live vom Server."))
            child(UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
                steps.forEachIndexed { index, step ->
                    child(kit.rule())
                    child(row(index + 1, step) { steps.firstOrNull { it.mark() != Mark.DONE } === step })
                }
            })
        })
    }

    private fun steps(): List<Step> {
        val state = { AdminState.latest }
        return listOf(
            Step("Event-Preset laden", "Laden", mark = {
                val s = state()
                when {
                    s == null || s.preset != "event" -> Mark.OPEN
                    s.presetChanged -> Mark.WARN
                    else -> Mark.DONE
                }
            }, press = { kit.run("hspreset load event confirm", "Event-Preset geladen") }),
            Step("Vorschau aus", "Aus", mark = {
                when (state()?.preview) {
                    false -> Mark.DONE
                    true -> Mark.WARN
                    null -> Mark.OPEN
                }
            }, press = { kit.run("hspreview aus", "Vorschau aus") }),
            Step("Markt an", "An", mark = { if (state()?.market == true) Mark.DONE else Mark.OPEN },
                press = { kit.run("hsmarkt an 80", "Markt an") }),
            Step("Gate öffnen", "Öffnen", mark = { if (state()?.gateOpen == true || RoundState.running) Mark.DONE else Mark.OPEN },
                press = { kit.run("hsgate open", "Gate offen") }),
            Step("Sucher wählen und starten", "Spieler", mark = { if (RoundState.running) Mark.DONE else Mark.OPEN },
                press = { open(PlayersPage.TITLE) }),
            Step("Gate schließen", "Schließen", mark = {
                if (RoundState.running && state()?.gateOpen == false) Mark.DONE else Mark.OPEN
            }, press = { kit.run("hsgate close", "Gate zu") }),
            Step("Border kleiner machen", "Border", mark = { Mark.OPEN }, press = { open(BorderPage.TITLE) }),
            Step("Runde beenden", "Beenden", danger = true,
                mark = { if (RoundState.phase == RoundState.Phase.ENDED) Mark.DONE else Mark.OPEN },
                press = { kit.run("hsround stop", "Runde beendet") }),
        )
    }

    private fun row(number: Int, step: Step, next: () -> Boolean): FlowLayout {
        val title = kit.text(step.title, Palette.TEXT)
        val status = kit.text("", Palette.MUTED)
        val digit = kit.text("$number", Palette.LABEL)
        val mark = UIContainers.horizontalFlow(Sizing.fixed(AdminStyle.MARK_SIZE), Sizing.fixed(AdminStyle.MARK_SIZE)).apply {
            horizontalAlignment(HorizontalAlignment.CENTER)
            verticalAlignment(VerticalAlignment.CENTER)
            child(digit)
        }
        val button = UIContainers.horizontalFlow(Sizing.content(), Sizing.content())
        var shownTone: Kit.Tone? = null
        kit.live.add {
            val now = step.mark()
            val tone = when {
                step.danger -> Kit.Tone.DANGER
                now == Mark.DONE -> Kit.Tone.QUIET
                next() -> Kit.Tone.PRIMARY
                else -> Kit.Tone.NORMAL
            }
            mark.surface(Surface.flat(now.fill))
            digit.color(Color.ofArgb(now.colour))
            if (shownTone != tone) {
                shownTone = tone
                button.clearChildren()
                button.child(kit.small(step.button, tone, Sizing.fixed(BUTTON_WIDTH), step.press))
            }
            status.text(Component.literal(now.word))
            status.color(Color.ofArgb(now.colour))
            title.color(Color.ofArgb(if (now == Mark.DONE) Palette.DETAIL else Palette.TEXT))
        }
        return UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(AdminStyle.ROW_HEIGHT)).apply {
            gap(10)
            verticalAlignment(VerticalAlignment.CENTER)
            child(mark)
            child(UIContainers.horizontalFlow(Sizing.expand(100), Sizing.content()).apply { child(title) })
            child(status)
            child(button)
        }
    }

    private companion object {
        const val BUTTON_WIDTH = 66
    }
}

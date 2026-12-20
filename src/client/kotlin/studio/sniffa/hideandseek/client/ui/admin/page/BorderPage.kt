package studio.sniffa.hideandseek.client.ui.admin.page

import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

class BorderPage(private val kit: Kit) {

    private class Pace(val label: String, val seconds: Int)

    fun build(): FlowLayout {
        val steps = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content())
        val nudges = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content())
        val paces = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(4)
            verticalAlignment(VerticalAlignment.CENTER)
        }
        var shownPace = -1
        var shownTarget: Int? = -1
        kit.live.add {
            val target = BorderZone.target()?.roundToInt()
            if (shownPace != chosen || shownTarget != target) {
                shownPace = chosen
                shownTarget = target
                drawPaces(paces)
                steps.clearChildren()
                steps.child(kit.grid(STEPS.map { kit.tile(step(it)) }, STEPS.size))
                nudges.clearChildren()
                nudges.child(kit.grid(nudgeActions(target).map { kit.tile(it) }, 5))
            }
        }
        return kit.page().apply {
            child(status())
            child(paces)
            child(UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
                gap(5)
                child(kit.heading("Schrumpfen auf", "Radius in Blöcken. Größer als jetzt lässt sie wachsen."))
                child(steps)
            })
            child(UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
                gap(5)
                child(kit.heading("Feinsteuern"))
                child(nudges)
            })
        }
    }

    private fun status(): FlowLayout {
        val radius = kit.text("", Palette.TEXT)
        val state = kit.text("", Palette.MUTED)
        val where = kit.text("", Palette.DETAIL)
        val filled = UIContainers.horizontalFlow(Sizing.fixed(0), Sizing.fixed(BAR_HEIGHT))
        val bar = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(BAR_HEIGHT)).apply {
            surface(Surface.flat(AdminStyle.CHIP))
            child(filled)
        }
        kit.live.add {
            val ring = BorderZone.current()
            if (ring == null) {
                radius.text(Component.literal("Keine Border"))
                state.text(Component.literal("startet mit der Runde"))
                where.text(Component.literal(""))
                filled.horizontalSizing(Sizing.fixed(0))
                return@add
            }
            val now = ring.radius.roundToInt()
            val target = BorderZone.target()?.roundToInt() ?: now
            val left = BorderZone.millisLeft()
            val (text, colour) = when (BorderZone.motion()) {
                BorderZone.Motion.SHRINKING -> "schrumpft auf $target  ·  noch ${clock(left)}" to Palette.ERROR
                BorderZone.Motion.GROWING -> "wächst auf $target  ·  noch ${clock(left)}" to Palette.BRAND
                BorderZone.Motion.STATIONARY -> "steht" to Palette.MUTED
            }
            radius.text(Component.literal("Radius $now"))
            state.text(Component.literal(text))
            state.color(Color.ofArgb(colour))
            val scale = max(BAR_MAX, max(ring.radius, target.toDouble()))
            val width = bar.width()
            filled.horizontalSizing(Sizing.fixed((width * (ring.radius / scale)).roundToInt().coerceIn(0, width)))
            filled.surface(Surface.flat(if (BorderZone.motion() == BorderZone.Motion.SHRINKING) Palette.ERROR else Palette.BRAND))
            val player = Minecraft.getInstance().player
            val edge = if (player == null) "" else {
                val toEdge = (ring.radius - hypot(player.x - ring.centerX, player.z - ring.centerZ)).roundToInt()
                if (toEdge >= 0) "   ·   du: $toEdge bis zum Rand" else "   ·   du: ${-toEdge} draußen"
            }
            where.text(Component.literal("Mitte ${ring.centerX.roundToInt()} / ${ring.centerZ.roundToInt()}$edge"))
        }
        return UIContainers.verticalFlow(Sizing.fill(100), Sizing.content()).apply {
            gap(5)
            padding(Insets.of(7, 7, 8, 8))
            surface(Surface.flat(AdminStyle.TILE))
            child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
                gap(8)
                verticalAlignment(VerticalAlignment.CENTER)
                child(radius)
                child(state)
            })
            child(bar)
            child(where)
        }
    }

    private fun drawPaces(row: FlowLayout) {
        row.clearChildren()
        row.child(kit.text("Dauer", Palette.MUTED).apply { margins(Insets.right(4)) })
        PACES.forEachIndexed { index, pace ->
            row.child(kit.chip(pace.label, Palette.BRAND, filled = index == chosen) { chosen = index })
        }
    }

    private fun step(radius: Int): Kit.Action {
        val pace = PACES[chosen]
        val now = BorderZone.current()?.radius?.roundToInt()
        return Kit.Action("$radius", if (pace.seconds == 0) "sofort" else "in ${pace.label}",
            "hsborder set $radius ${pace.seconds}",
            tone = if (now != null && radius >= now) Kit.Tone.QUIET else Kit.Tone.NORMAL)
    }

    private fun nudgeActions(target: Int?): List<Kit.Action> {
        val seconds = PACES[chosen].seconds
        val ring = BorderZone.current()
        return listOfNotNull(
            target?.let { Kit.Action("−$NUDGE", "auf ${max(MIN_RADIUS, it - NUDGE)}", "hsborder set ${max(MIN_RADIUS, it - NUDGE)} $seconds") },
            target?.let { Kit.Action("+$NUDGE", "auf ${it + NUDGE}", "hsborder set ${it + NUDGE} $seconds") },
            ring?.let { Kit.Action("Anhalten", "bleibt stehen", press = {
                BorderZone.current()?.let { now -> kit.run("hsborder set ${now.radius.roundToInt()} 0", "Border angehalten") }
            }) },
            ring?.let { Kit.Action("Mitte hier", "Radius bleibt", press = {
                BorderZone.current()?.let { now -> kit.run("hsborder here ${now.radius.roundToInt()}", "Mitte bei dir") }
            }) },
            Kit.Action("Border aus", "keine Grenze", "hsborder off", tone = Kit.Tone.DANGER),
        )
    }

    private fun clock(millis: Long): String {
        val seconds = ((millis + 999) / 1000).toInt()
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }

    companion object {
        const val TITLE = "Border"
        private val PACES = listOf(Pace("sofort", 0), Pace("30 s", 30), Pace("1 Min", 60), Pace("2 Min", 120), Pace("5 Min", 300))
        private val STEPS = listOf(450, 350, 250, 150, 80)
        private var chosen = 2
        private const val NUDGE = 50
        private const val MIN_RADIUS = 10
        private const val BAR_HEIGHT = 4
        private const val BAR_MAX = 600.0
    }
}

package studio.sniffa.hideandseek.client.ui.admin.voice

import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle
import studio.sniffa.hideandseek.client.ui.admin.widget.Face
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit
import studio.sniffa.hideandseek.client.ui.theme.Palette
import studio.sniffa.hideandseek.net.payload.admin.VoiceStatePayload

class VoicePage(private val kit: Kit) {

    private enum class Mic(val texture: String) { ON("mic_on"), IDLE("mic_idle"), OFF("mic_off") }

    private data class Row(val name: String, val mic: Mic, val onStage: Boolean, val muted: Boolean)

    fun build(): FlowLayout {
        val status = kit.text("", Palette.MUTED)
        val modeIcon = UIContainers.horizontalFlow(Sizing.content(), Sizing.content())
        val modeText = kit.text("", Palette.TEXT)
        val list = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content())
        var shown: Pair<VoiceStatePayload?, List<Row>>? = null
        kit.live.add {
            val state = VoiceState.latest
            val rows = rows(state)
            if (shown == state to rows) return@add
            shown = state to rows
            val stage = state?.stage == true
            modeIcon.clearChildren()
            modeIcon.child(icon(if (stage) Mic.IDLE else Mic.ON, 2))
            modeText.text(Component.literal(if (state == null) "Warte auf den Server …" else if (stage) "Nur Bühne spricht" else "Alle sprechen"))
            modeText.color(io.wispforest.owo.ui.core.Color.ofArgb(if (stage) Palette.GOLD else Palette.TEXT))
            val mutedCount = state?.muted?.size ?: 0
            status.text(Component.literal(when {
                state == null -> ""
                stage -> "${rows.count { it.onStage }} auf der Bühne" + if (mutedCount > 0) "  ·  $mutedCount stumm" else ""
                mutedCount > 0 -> "$mutedCount einzeln stumm"
                else -> "Niemand ist stumm"
            }))
            list.clearChildren()
            rows.forEach {
                list.child(kit.rule())
                list.child(row(it))
            }
            if (rows.isEmpty()) list.child(kit.text("Niemand online.", Palette.DETAIL))
        }
        return kit.page().apply {
            child(kit.card().apply { child(UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content()).apply {
                gap(8)
                verticalAlignment(VerticalAlignment.CENTER)
                child(modeIcon)
                child(UIContainers.verticalFlow(Sizing.expand(100), Sizing.content()).apply {
                    gap(3)
                    child(modeText)
                    child(status)
                })
                child(kit.small("Alle sprechen") { kit.run("hsvoice alle", "Alle dürfen sprechen") })
                child(kit.small("Nur Bühne") { kit.run("hsvoice bühne", "Nur die Bühne spricht") })
            }) })
            child(kit.card().apply {
                child(kit.heading("Spieler", "Gruppen im Voice-Chat sind aus."))
                child(list)
            })
        }
    }

    private fun row(row: Row): FlowLayout =
        UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(AdminStyle.ROW_HEIGHT)).apply {
            gap(6)
            verticalAlignment(VerticalAlignment.CENTER)
            child(icon(row.mic, 1))
            child(Face(row.name))
            child(UIContainers.horizontalFlow(Sizing.expand(100), Sizing.content()).apply {
                gap(6)
                child(kit.text(row.name, if (row.mic == Mic.ON) Palette.TEXT else Palette.DETAIL))
                if (row.onStage) child(kit.text("Bühne", Palette.GOLD))
                if (row.muted) child(kit.text("stumm", AdminStyle.DANGER_TEXT))
            })
            child(kit.small(if (row.onStage) "Von Bühne" else "Auf Bühne", Kit.Tone.QUIET, Sizing.fixed(STAGE_W)) {
                kit.run("hsvoice ${if (row.onStage) "weg" else "dazu"} ${row.name}",
                    if (row.onStage) "${row.name} ist nicht mehr auf der Bühne" else "${row.name} ist auf der Bühne")
            })
            child(kit.small(if (row.muted) "Laut" else "Stumm", if (row.muted) Kit.Tone.NORMAL else Kit.Tone.DANGER, Sizing.fixed(MUTE_W)) {
                kit.run("hsvoice ${if (row.muted) "laut" else "stumm"} ${row.name}",
                    if (row.muted) "${row.name} darf wieder sprechen" else "${row.name} ist stumm")
            })
        }

    private fun icon(mic: Mic, scale: Int) =
        UIComponents.texture(HideAndSeek.id("textures/gui/sprites/admin/${mic.texture}.png"), 0, 0, ICON_W, ICON_H, ICON_W, ICON_H).apply {
            horizontalSizing(Sizing.fixed(ICON_W * scale))
            verticalSizing(Sizing.fixed(ICON_H * scale))
            blend(true)
        }

    private fun rows(state: VoiceStatePayload?): List<Row> {
        val infos = Minecraft.getInstance().connection?.onlinePlayers ?: return emptyList()
        val speakers = state?.speakers?.map { it.lowercase() }?.toSet() ?: emptySet()
        val muted = state?.muted?.map { it.lowercase() }?.toSet() ?: emptySet()
        val stage = state?.stage == true
        return infos.map { info ->
            val name = info.profile.name()
            val key = name.lowercase()
            val onStage = key in speakers
            val isMuted = key in muted
            val mic = when {
                isMuted -> Mic.OFF
                stage && !onStage -> Mic.IDLE
                else -> Mic.ON
            }
            Row(name, mic, onStage, isMuted)
        }.sortedWith(compareBy<Row> { !it.onStage }.thenBy { it.muted }.thenBy { it.name.lowercase() })
    }

    companion object {
        const val TITLE = "Voice"
        private const val ICON_W = 10
        private const val ICON_H = 12
        private const val STAGE_W = 66
        private const val MUTE_W = 44
    }
}

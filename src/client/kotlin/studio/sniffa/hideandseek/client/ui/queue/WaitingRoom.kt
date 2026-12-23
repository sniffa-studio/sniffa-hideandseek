package studio.sniffa.hideandseek.client.ui.queue

import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess
import net.minecraft.client.gui.screens.dialog.DialogScreen
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.ClickEvent
import net.minecraft.resources.Identifier
import net.minecraft.server.dialog.Dialog
import net.minecraft.server.dialog.NoticeDialog
import net.minecraft.util.Util

object WaitingRoom {

    val LEAVE: Identifier = Identifier.fromNamespaceAndPath("sniffa", "leave_queue")

    private const val NEW_WAIT_MILLIS = 10_000L

    class Place(val number: Int, val all: Int, val state: String, val opensAt: Long)

    var movedAt = 0L
        private set
    private var number = 0
    private var seenAt = 0L

    @JvmStatic
    fun swap(dialog: Dialog, previous: Screen?, access: DialogConnectionAccess): DialogScreen<*>? {
        if (dialog !is NoticeDialog) return null
        val click = dialog.action().action().flatMap { it.createAction(emptyMap()) }.orElse(null) as? ClickEvent.Custom
        if (click == null || click.id() != LEAVE) return null
        val told = click.payload().orElse(null) as? CompoundTag ?: return null
        val place = Place(
            told.getIntOr("place", 0),
            told.getIntOr("all", 0),
            told.getStringOr("state", ""),
            told.getLongOr("opens_in", -1L).let { if (it < 0) -1L else Util.getMillis() + it },
        )
        if (place.number <= 0) return null
        remember(place.number)
        return WaitingRoomScreen(previous, dialog, access, place)
    }

    fun seen() {
        seenAt = Util.getMillis()
    }

    private fun remember(now: Int) {
        if (Util.getMillis() - seenAt > NEW_WAIT_MILLIS) {
            number = now
        }
        if (now != number) movedAt = Util.getMillis()
        number = now
        seen()
    }
}

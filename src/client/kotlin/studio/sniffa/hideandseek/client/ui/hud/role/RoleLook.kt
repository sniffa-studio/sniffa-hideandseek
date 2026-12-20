package studio.sniffa.hideandseek.client.ui.hud.role

import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.setup.Keybindings
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.theme.Palette

data class RoleLook(
    val title: String,
    val colour: Int,
    val key: Component?,
    val action: String,
    val ready: Boolean,
    val mapKey: Component? = null,
) {

    companion object {
        fun current(): RoleLook {
            val hiding = RoundState.phase == RoundState.Phase.HIDING
            return when (RoundState.role) {
                RoundState.Role.SEEKER -> RoleLook(
                    "ꜱᴜᴄʜᴇʀ", Palette.ERROR, Keybindings.shopKey(),
                    if (hiding) "Rad ab der Jagd" else "Fähigkeiten-Rad", !hiding,
                )
                RoundState.Role.HIDER -> RoleLook(
                    "ᴠᴇʀꜱᴛᴇᴄᴋᴇʀ", Palette.BRAND, Keybindings.shopKey(),
                    if (hiding) "Rad ab der Jagd" else "Fähigkeiten-Rad", !hiding,
                    Keybindings.mapKey(),
                )
                RoundState.Role.STAFF -> RoleLook(
                    "ʀᴇɢɪᴇ", Palette.MUTED, Keybindings.watchKey(), "Teleporter", true,
                )
                RoundState.Role.SPECTATOR -> RoleLook("ᴢᴜꜱᴄʜᴀᴜᴇʀ", Palette.MUTED, null, "", false)
            }
        }
    }
}

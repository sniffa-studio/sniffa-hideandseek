package studio.sniffa.hideandseek.client.setup

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import net.minecraft.server.permissions.Permissions
import org.lwjgl.glfw.GLFW
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.ability.AbilityCatalog
import studio.sniffa.hideandseek.client.map.MapState
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.admin.AdminScreen
import studio.sniffa.hideandseek.client.ui.shop.AbilityShopScreen
import studio.sniffa.hideandseek.client.ui.shop.HeldKeys
import studio.sniffa.hideandseek.client.winter.post.WinterPost

object Keybindings {

    private val CATEGORY: KeyMapping.Category = KeyMapping.Category.register(HideAndSeek.id("main"))

    private lateinit var openShop: KeyMapping
    private lateinit var openWatch: KeyMapping
    private lateinit var cycleWinter: KeyMapping
    private lateinit var openAdmin: KeyMapping
    private lateinit var openMap: KeyMapping

    fun install() {
        openShop = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.hideandseek.open_shop", GLFW.GLFW_KEY_Z, CATEGORY)
        )

        openWatch = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.hideandseek.open_watch", GLFW.GLFW_KEY_R, CATEGORY)
        )

        cycleWinter = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.hideandseek.fog", GLFW.GLFW_KEY_K, CATEGORY)
        )

        openMap = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.hideandseek.map", GLFW.GLFW_KEY_J, CATEGORY)
        )

        openAdmin = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.hideandseek.admin", GLFW.GLFW_KEY_U, CATEGORY)
        )

        ClientTickEvents.END_CLIENT_TICK.register { client ->
            while (openAdmin.consumeClick()) {
                if (client.player?.permissions()?.hasPermission(Permissions.COMMANDS_GAMEMASTER) == true) {
                    open(client, AdminScreen())
                }
            }
            while (cycleWinter.consumeClick()) {
                client.player?.sendOverlayMessage(Component.literal("Nebel und Leuchten: " + WinterPost.cycle().label))
            }
            while (openMap.consumeClick()) {
                map(client)
            }
            while (openWatch.consumeClick()) {
                watch(client)
            }
            while (openShop.consumeClick()) {
                val refusal = why(client) ?: run {
                    open(client, AbilityShopScreen())
                    continue
                }
                client.player?.sendOverlayMessage(Component.literal(refusal))
            }
        }
    }

    private fun why(client: Minecraft): String? = when {
        client.player == null -> ""
        RoundState.phase == RoundState.Phase.HIDING ->
            "Solange versteckt wird, kauft niemand."
        RoundState.clock == RoundState.Clock.PAUSED ->
            "Die Runde ist pausiert."
        AbilityCatalog.forSide(RoundState.side).isEmpty() ->
            if (RoundState.running) "Du schaust nur zu." else "Es läuft keine Runde."
        else -> null
    }

    fun adminKey(event: KeyEvent): Boolean = openAdmin.matches(event)

    fun adminHint(): String = "${openAdmin.translatedKeyMessage.string} oder Esc schließt"

    fun shopHeld(): Boolean = HeldKeys.down(openShop)

    fun shopKey(): Component = openShop.translatedKeyMessage

    fun watchKey(): Component = openWatch.translatedKeyMessage

    fun mapKey(): Component = openMap.translatedKeyMessage

    fun winterKey(): Component = cycleWinter.translatedKeyMessage

    private fun map(client: Minecraft) {
        val player = client.player ?: return
        if (client.gui.screen() != null) return
        if (!Switches.on(Switches.HIDER_MAP)) {
            player.sendOverlayMessage(Component.literal("Die Karte ist gerade ausgeschaltet."))
            return
        }
        if (RoundState.role != RoundState.Role.HIDER || !RoundState.running) {
            player.sendOverlayMessage(Component.literal("Die Karte gibt es nur für Verstecker, während eine Runde läuft."))
            return
        }
        MapState.requestView()
    }

    private fun watch(client: Minecraft) {
        val player = client.player ?: return
        if (client.gui.screen() != null) return
        if (RoundState.role != RoundState.Role.STAFF || !RoundState.running) {
            player.sendOverlayMessage(Component.literal("Der Teleporter ist nur für die Regie, während eine Runde läuft."))
            return
        }
        player.connection.sendCommand("hswatch")
    }

    private fun open(client: Minecraft, screen: Screen) {
        if (client.gui.screen() != null) return
        client.gui.setScreen(screen)
    }
}

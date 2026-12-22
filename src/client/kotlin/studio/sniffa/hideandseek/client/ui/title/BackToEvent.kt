package studio.sniffa.hideandseek.client.ui.title

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.Screens
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractButton
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.ConnectScreen
import net.minecraft.client.gui.screens.DisconnectedScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.multiplayer.ServerData
import net.minecraft.client.multiplayer.resolver.ServerAddress
import net.minecraft.network.chat.Component
import net.minecraft.util.Util
import studio.sniffa.hideandseek.client.net.Handshake
import studio.sniffa.hideandseek.client.ui.title.winter.GiftButtons

object BackToEvent {

    private const val WIDTH = 200
    private const val HEIGHT = 24
    private const val GAP = 10

    private var shownButton: Button? = null

    fun install() {
        ScreenEvents.AFTER_INIT.register { _, screen, width, height ->
            if (screen !is DisconnectedScreen) return@register
            val address = Handshake.eventAddress ?: return@register

            val buttons = Screens.getWidgets(screen)
            shownButton?.let { buttons.remove(it) }
            val below = buttons.maxOfOrNull { it.y + it.height }?.plus(GAP) ?: (height / 2 + 40)
            val back = Button.builder(Component.translatable("menu.hideandseek.back_to_event")) { connect(address) }
                .bounds(width / 2 - WIDTH / 2, below, WIDTH, HEIGHT)
                .build()
            buttons.add(back)
            shownButton = back
            ScreenEvents.afterExtract(screen).register { _, graphics, _, _, _ ->
                val shown = Screens.getWidgets(screen).filter { it.visible && it is AbstractButton }
                GiftButtons.draw(graphics, shown, { it === back }, Util.getMillis())
            }
        }
    }

    private fun connect(address: String) {
        val client = Minecraft.getInstance()
        val parent: Screen = TitleScreen()
        ConnectScreen.startConnecting(
            parent,
            client,
            ServerAddress.parseString(address),
            ServerData("Sniffa Event", address, ServerData.Type.OTHER),
            false,
            null,
        )
    }
}

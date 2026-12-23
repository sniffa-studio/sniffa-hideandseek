package studio.sniffa.hideandseek.client.setup

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.setup.memory.GuardMemory

object ShaderGuard {

    private val LOGGER = LoggerFactory.getLogger("${HideAndSeek.MOD_ID}/shaders")

    private const val API = "net.irisshaders.iris.api.v0.IrisApi"
    private const val CONFIG = "net.irisshaders.iris.api.v0.IrisApiConfig"

    private const val CHECK_EVERY_TICKS = 100

    @Volatile
    private var turnedOff = false

    @Volatile
    private var guarding = false

    private var ticks = 0

    private val memory = GuardMemory("shaders")

    fun install() {
        ClientLifecycleEvents.CLIENT_STARTED.register {
            turnedOff = memory.left() != null
            restore()
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { leave() } }
        ClientLifecycleEvents.CLIENT_STOPPING.register { leave() }
        ClientTickEvents.END_CLIENT_TICK.register { recheck() }
    }

    fun onEventJoined() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return
        guarding = true
        Minecraft.getInstance().execute { switchOff("Shader sind während des Events aus. Danach gehen sie wieder an.") }
    }

    private fun recheck() {
        if (!guarding || ++ticks < CHECK_EVERY_TICKS) return
        ticks = 0
        switchOff("Shader bleiben während des Events aus.")
    }

    private fun switchOff(message: String) {
        if (!shadersOn() || !switchShaders(false)) return
        turnedOff = true
        memory.keep(listOf("on"))
        LOGGER.info("Turned shaders off for the event.")
        Minecraft.getInstance().player?.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW))
    }

    private fun leave() {
        guarding = false
        ticks = 0
        restore()
    }

    private fun restore() {
        if (!turnedOff) return
        turnedOff = false
        if (!switchShaders(true)) return
        memory.forget()
        LOGGER.info("Turned shaders back on.")
    }

    private fun config(): Any? = try {
        val api = Class.forName(API)
        val instance = api.getMethod("getInstance").invoke(null)
        api.getMethod("getConfig").invoke(instance)
    } catch (failure: Throwable) {
        LOGGER.warn("Iris is loaded but its API could not be reached: {}", failure.toString())
        null
    }

    private fun shadersOn(): Boolean {
        val config = config() ?: return false
        return try {
            Class.forName(CONFIG).getMethod("areShadersEnabled").invoke(config) as Boolean
        } catch (failure: Throwable) {
            LOGGER.warn("Could not ask Iris whether shaders are on: {}", failure.toString())
            false
        }
    }

    private fun switchShaders(on: Boolean): Boolean {
        val config = config() ?: return false
        return try {
            Class.forName(CONFIG).getMethod("setShadersEnabledAndApply", Boolean::class.javaPrimitiveType)
                .invoke(config, on)
            true
        } catch (failure: Throwable) {
            LOGGER.warn("Could not switch Iris shaders {}: {}", if (on) "on" else "off", failure.toString())
            false
        }
    }
}

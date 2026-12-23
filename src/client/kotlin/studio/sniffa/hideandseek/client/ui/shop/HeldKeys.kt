package studio.sniffa.hideandseek.client.ui.shop

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW

object HeldKeys {

    private val held = HashMap<KeyMapping, Boolean>()

    fun down(mapping: KeyMapping): Boolean {
        val key = KeyMappingHelper.getBoundKeyOf(mapping)
        if (key == InputConstants.UNKNOWN) return false
        val window = Minecraft.getInstance().window
        return when (key.type) {
            InputConstants.Type.MOUSE -> GLFW.glfwGetMouseButton(window.handle(), key.value) == GLFW.GLFW_PRESS
            else -> InputConstants.isKeyDown(window, key.value)
        }
    }

    fun begin() {
        val options = Minecraft.getInstance().options
        held[options.keyShift] = down(options.keyShift)
        held[options.keySprint] = down(options.keySprint)
    }

    fun walk() {
        val options = Minecraft.getInstance().options
        press(options.keyShift, options.toggleCrouch().get())
        press(options.keySprint, options.toggleSprint().get())
        for (mapping in listOf(options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump)) {
            mapping.setDown(down(mapping))
        }
    }

    private fun press(mapping: KeyMapping, toggles: Boolean) {
        val now = down(mapping)
        if (held.put(mapping, now) == now && toggles) return
        mapping.setDown(now)
    }
}

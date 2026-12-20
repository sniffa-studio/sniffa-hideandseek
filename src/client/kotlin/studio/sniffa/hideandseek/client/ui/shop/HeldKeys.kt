package studio.sniffa.hideandseek.client.ui.shop

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW

object HeldKeys {

    fun down(mapping: KeyMapping): Boolean {
        val key = KeyMappingHelper.getBoundKeyOf(mapping)
        if (key == InputConstants.UNKNOWN) return false
        val window = Minecraft.getInstance().window
        return when (key.type) {
            InputConstants.Type.MOUSE -> GLFW.glfwGetMouseButton(window.handle(), key.value) == GLFW.GLFW_PRESS
            else -> InputConstants.isKeyDown(window, key.value)
        }
    }

    fun walk() {
        val options = Minecraft.getInstance().options
        for (mapping in listOf(options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump, options.keyShift, options.keySprint)) {
            mapping.setDown(down(mapping))
        }
    }
}

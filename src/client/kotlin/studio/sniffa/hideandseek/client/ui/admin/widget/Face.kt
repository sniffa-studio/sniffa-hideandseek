package studio.sniffa.hideandseek.client.ui.admin.widget

import io.wispforest.owo.ui.base.BaseUIComponent
import io.wispforest.owo.ui.core.OwoUIGraphics
import io.wispforest.owo.ui.core.Sizing
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.PlayerFaceExtractor
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle

class Face(private val player: String) : BaseUIComponent() {

    init {
        sizing(Sizing.fixed(AdminStyle.FACE_SIZE), Sizing.fixed(AdminStyle.FACE_SIZE))
    }

    override fun draw(graphics: OwoUIGraphics, mouseX: Int, mouseY: Int, partialTicks: Float, delta: Float) {
        val info = Minecraft.getInstance().connection?.getPlayerInfo(player) ?: return
        PlayerFaceExtractor.extractRenderState(graphics, info.skin, x, y, AdminStyle.FACE_SIZE)
    }
}

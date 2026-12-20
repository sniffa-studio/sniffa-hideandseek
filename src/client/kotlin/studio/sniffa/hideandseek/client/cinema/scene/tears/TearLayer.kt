package studio.sniffa.hideandseek.client.cinema.scene.tears

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.renderer.entity.layers.RenderLayer
import net.minecraft.client.renderer.entity.player.AvatarRenderer
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.OverlayTexture
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene

class TearLayer(parent: RenderLayerParent<AvatarRenderState, PlayerModel>) : RenderLayer<AvatarRenderState, PlayerModel>(parent) {

    override fun submit(poseStack: PoseStack, collector: SubmitNodeCollector, light: Int, state: AvatarRenderState, yRot: Float, xRot: Float) {
        val tears = SeekerScene.tears(state.id) ?: return
        if (state.isInvisible) return
        poseStack.pushPose()
        parentModel.head.translateAndRotate(poseStack)
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE)) { pose, consumer ->
            val length = maxOf(1f, Math.round(STREAK * tears.streak).toFloat())
            for (cheek in CHEEKS) {
                quad(pose, consumer, cheek, EYE_BOTTOM, cheek + 1f, EYE_BOTTOM + length, light)
            }
            if (tears.drop >= 0f) {
                val cheek = if (tears.dropSide > 0) CHEEKS[1] else CHEEKS[0]
                val top = EYE_BOTTOM + STREAK + tears.drop * DROP_FALL
                quad(pose, consumer, cheek, top, cheek + 1f, top + 1f, light)
            }
        }
        poseStack.popPose()
    }

    private fun quad(pose: PoseStack.Pose, consumer: VertexConsumer, x0: Float, y0: Float, x1: Float, y1: Float, light: Int) {
        val z = FACE * PX
        vertex(pose, consumer, x0 * PX, y1 * PX, z, 0f, 1f, light)
        vertex(pose, consumer, x1 * PX, y1 * PX, z, 1f, 1f, light)
        vertex(pose, consumer, x1 * PX, y0 * PX, z, 1f, 0f, light)
        vertex(pose, consumer, x0 * PX, y0 * PX, z, 0f, 0f, light)
    }

    private fun vertex(pose: PoseStack.Pose, consumer: VertexConsumer, x: Float, y: Float, z: Float, u: Float, v: Float, light: Int) {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0f, 0f, -1f)
    }

    companion object {
        private val TEXTURE = HideAndSeek.id("textures/cinema/tear.png")
        private const val PX = 1f / 16f
        private const val FACE = -4.56f
        private const val EYE_BOTTOM = -3f
        private const val STREAK = 3f
        private const val DROP_FALL = 6f
        private val CHEEKS = floatArrayOf(-3f, 2f)

        @Suppress("UNCHECKED_CAST")
        fun install() {
            LivingEntityRenderLayerRegistrationCallback.EVENT.register { _, renderer, helper, _ ->
                if (renderer is AvatarRenderer<*>) {
                    helper.register(TearLayer(renderer as RenderLayerParent<AvatarRenderState, PlayerModel>))
                }
            }
        }
    }
}

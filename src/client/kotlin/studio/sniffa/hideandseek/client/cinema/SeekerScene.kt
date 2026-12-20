package studio.sniffa.hideandseek.client.cinema

import com.mojang.blaze3d.vertex.PoseStack
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.model.HumanoidModel
import studio.sniffa.hideandseek.client.cinema.scene.Bubble
import studio.sniffa.hideandseek.client.cinema.scene.PhoneGlow
import studio.sniffa.hideandseek.client.cinema.scene.RevealShot
import studio.sniffa.hideandseek.client.cinema.scene.SceneBubbles
import studio.sniffa.hideandseek.client.cinema.scene.SceneCamera
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector
import studio.sniffa.hideandseek.client.cinema.scene.ScenePose
import studio.sniffa.hideandseek.client.cinema.scene.SceneScore
import studio.sniffa.hideandseek.client.cinema.scene.SceneTears
import studio.sniffa.hideandseek.client.cinema.scene.Tears
import studio.sniffa.hideandseek.net.payload.cinema.ScenePayload

object SeekerScene {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE) { payload, _ -> SceneDirector.start(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> SceneDirector.playing.clear() }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { PhoneGlow.draw() })
        ClientTickEvents.END_CLIENT_TICK.register {
            SceneScore.tick()
            SceneTears.sniffle()
        }
    }

    @JvmStatic
    fun filming(): Boolean {
        val level = Minecraft.getInstance().level ?: return false.also { RevealShot.resetFov() }
        SceneDirector.forgetVanished(level)
        return SceneDirector.filming(level)
    }

    @JvmStatic
    fun camera(): DoubleArray? = SceneCamera.frame()

    @JvmStatic
    fun fovOffset(): Float = RevealShot.fovOffset()

    fun bubbles(): List<Bubble> = SceneBubbles.visible()

    @JvmStatic
    fun tears(entityId: Int): Tears? = SceneTears.of(entityId)

    @JvmStatic
    fun pose(model: HumanoidModel<*>, entityId: Int) = ScenePose.pose(model, entityId)

    @JvmStatic
    fun root(entityId: Int, poseStack: PoseStack) = ScenePose.root(entityId, poseStack)

    @JvmStatic
    fun hidesPhone(entityId: Int): Boolean = ScenePose.hidesPhone(entityId)
}

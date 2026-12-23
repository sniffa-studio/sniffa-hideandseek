package studio.sniffa.hideandseek.client.cinema.scene

import com.mojang.blaze3d.vertex.PoseStack
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.model.HumanoidModel
import studio.sniffa.hideandseek.client.cinema.scene.camera.RevealShot
import studio.sniffa.hideandseek.client.cinema.scene.camera.SceneCamera
import studio.sniffa.hideandseek.client.cinema.scene.phone.Bubble
import studio.sniffa.hideandseek.client.cinema.scene.phone.PhoneGlow
import studio.sniffa.hideandseek.client.cinema.scene.phone.SceneBubbles
import studio.sniffa.hideandseek.client.cinema.scene.pose.ScenePose
import studio.sniffa.hideandseek.client.cinema.scene.score.SceneScore
import studio.sniffa.hideandseek.client.cinema.scene.tears.SceneTears
import studio.sniffa.hideandseek.client.cinema.scene.tears.Tears
import studio.sniffa.hideandseek.net.payload.cinema.ScenePayload

object SeekerScene {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE) { payload, _ -> SceneDirector.start(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { SceneDirector.playing.clear() } }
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

package studio.sniffa.hideandseek.client.cinema.scene.pose

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.ModelPart
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.smooth
import studio.sniffa.hideandseek.client.cinema.scene.tears.SceneTears.TEARS_FROM
import studio.sniffa.hideandseek.client.cinema.scene.tears.SceneTears.TEARS_UNTIL_BEFORE_PHONE

object ScenePose {

    private const val DEGREES = (Math.PI / 180.0).toFloat()
    private const val SOB_RATE = 15f
    private const val SOB_SHAKE = 0.035f
    private const val SAD_HEAD = 0.52f
    private const val SAD_BODY = 0.1f
    private const val SAD_ARMS = 0.35f
    private const val SAD_LEGS = 0.7f
    private const val LOOK_UP_FROM = 0.55

    fun pose(model: HumanoidModel<*>, entityId: Int) {
        val posed = SceneDirector.posing(entityId)
        if (posed == null) {
            sadWalk(model, entityId)
            return
        }
        val (clip, time) = posed
        turn(model.head, clip, "bipedHead", time)
        turn(model.body, clip, "bipedBody", time)
        turn(model.rightArm, clip, "bipedRightArm", time)
        turn(model.leftArm, clip, "bipedLeftArm", time)
        turn(model.rightLeg, clip, "bipedRightLeg", time)
        turn(model.leftLeg, clip, "bipedLeftLeg", time)
        if (SceneDirector.playing[entityId]?.revealAt == 0L) {
            sob(model, clip, time)
        }
    }

    fun root(entityId: Int, poseStack: PoseStack) {
        val (clip, time) = SceneDirector.seconds(entityId) ?: return
        clip.tracks["bipedRig.position"]?.at(time)?.let {
            poseStack.translate(-it[0] / 16f, it[1] / 16f, it[2] / 16f)
        }
        clip.tracks["bipedRig.rotation"]?.at(time)?.let {
            poseStack.mulPose(Axis.XP.rotationDegrees(it[0]))
            poseStack.mulPose(Axis.YP.rotationDegrees(-it[1]))
            poseStack.mulPose(Axis.ZP.rotationDegrees(-it[2]))
        }
    }

    fun hidesPhone(entityId: Int): Boolean {
        val (clip, time) = SceneDirector.seconds(entityId) ?: return false
        return time >= clip.phoneGone
    }

    private fun sadWalk(model: HumanoidModel<*>, entityId: Int) {
        val scene = SceneDirector.playing[entityId] ?: return
        if (scene.revealAt != 0L) return
        val time = ((System.nanoTime() - scene.startedAt) / 1.0e9).toFloat()
        if (time <= scene.clip.length) return
        val settle = ((time - scene.clip.length) / 0.8f).coerceIn(0f, 1f)
        val rise = if (scene.riserAt == 0L) 0.0 else ((System.nanoTime() - scene.riserAt).toDouble() / scene.riserNanos).coerceIn(0.0, 1.0)
        val lift = smooth(((rise - LOOK_UP_FROM) / (1.0 - LOOK_UP_FROM)).coerceIn(0.0, 1.0)).toFloat()
        val sad = settle * (1f - lift)
        model.head.xRot += SAD_HEAD * sad
        model.body.xRot += SAD_BODY * sad
        model.rightArm.xRot *= 1f - (1f - SAD_ARMS) * sad
        model.leftArm.xRot *= 1f - (1f - SAD_ARMS) * sad
        model.rightArm.zRot += 0.05f * sad
        model.leftArm.zRot -= 0.05f * sad
        model.rightLeg.xRot *= 1f - (1f - SAD_LEGS) * sad
        model.leftLeg.xRot *= 1f - (1f - SAD_LEGS) * sad
    }

    private fun sob(model: HumanoidModel<*>, clip: SceneClip, time: Float) {
        if (clip.phoneGone == Float.MAX_VALUE || time < TEARS_FROM || time > clip.phoneGone - TEARS_UNTIL_BEFORE_PHONE) return
        val wave = Math.sin(time * SOB_RATE.toDouble()).toFloat()
        val bursts = Math.max(0.0, Math.sin(time * 1.9)).toFloat()
        val shake = SOB_SHAKE * wave * bursts
        model.body.zRot += shake
        model.rightArm.zRot += shake
        model.leftArm.zRot += shake
        model.head.zRot += shake * 0.6f
    }

    private fun turn(part: ModelPart, clip: SceneClip, bone: String, time: Float) {
        val rotation = clip.tracks["$bone.rotation"]?.at(time) ?: return
        part.xRot = -rotation[0] * DEGREES
        part.yRot = rotation[1] * DEGREES
        part.zRot = -rotation[2] * DEGREES
    }
}

package studio.sniffa.client.cinema

import com.google.gson.JsonParser
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.ModelPart
import studio.sniffa.net.payload.cinema.ScenePayload
import java.io.InputStreamReader

object SeekerScene {

    private const val TICK_NANOS = 50_000_000L
    private const val KEEP_AFTER_SECONDS = 60f
    private const val DEGREES = (Math.PI / 180.0).toFloat()

    private class Track(val times: FloatArray, val values: Array<FloatArray>) {
        fun at(time: Float): FloatArray {
            if (time <= times[0]) {
                return values[0]
            }
            val last = times.size - 1
            if (time >= times[last]) {
                return values[last]
            }
            var high = 1
            while (times[high] < time) {
                high++
            }
            val low = high - 1
            val span = times[high] - times[low]
            val mix = if (span <= 0f) 1f else (time - times[low]) / span
            val from = values[low]
            val to = values[high]
            return FloatArray(3) { from[it] + (to[it] - from[it]) * mix }
        }
    }

    private class Clip(val length: Float, val phoneGone: Float, val tracks: Map<String, Track>)

    private class Playing(val clip: Clip, val startedAt: Long)

    private val clips = HashMap<String, Clip?>()
    private val playing = HashMap<Int, Playing>()

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE) { payload, _ -> start(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> playing.clear() }
    }

    private fun start(payload: ScenePayload) {
        val clip = clips.getOrPut(payload.scene) { load(payload.scene) } ?: return
        playing[payload.entityId] = Playing(clip, System.nanoTime() - payload.elapsedTicks * TICK_NANOS)
    }

    private fun load(name: String): Clip? {
        if (!name.matches(Regex("[a-z0-9_]+"))) {
            return null
        }
        val stream = SeekerScene::class.java.getResourceAsStream("/assets/hideandseek/scenes/$name.json") ?: return null
        val root = stream.use { JsonParser.parseReader(InputStreamReader(it, Charsets.UTF_8)).asJsonObject }
        val tracks = HashMap<String, Track>()
        for ((bone, channels) in root.getAsJsonObject("bones").entrySet()) {
            for ((channel, keys) in channels.asJsonObject.entrySet()) {
                val list = keys.asJsonArray
                val times = FloatArray(list.size()) { list[it].asJsonArray[0].asFloat }
                val values = Array(list.size()) { index ->
                    val key = list[index].asJsonArray
                    floatArrayOf(key[1].asFloat, key[2].asFloat, key[3].asFloat)
                }
                tracks["$bone.$channel"] = Track(times, values)
            }
        }
        return Clip(root.get("length").asFloat, root.get("phone_gone")?.asFloat ?: Float.MAX_VALUE, tracks)
    }

    private fun seconds(entityId: Int): Pair<Clip, Float>? {
        val scene = playing[entityId] ?: return null
        val time = (System.nanoTime() - scene.startedAt) / 1.0e9f
        if (time > scene.clip.length + KEEP_AFTER_SECONDS) {
            playing.remove(entityId)
            return null
        }
        return scene.clip to time.coerceIn(0f, scene.clip.length)
    }

    @JvmStatic
    fun pose(model: HumanoidModel<*>, entityId: Int) {
        val (clip, time) = seconds(entityId) ?: return
        turn(model.head, clip, "bipedHead", time)
        turn(model.body, clip, "bipedBody", time)
        turn(model.rightArm, clip, "bipedRightArm", time)
        turn(model.leftArm, clip, "bipedLeftArm", time)
        turn(model.rightLeg, clip, "bipedRightLeg", time)
        turn(model.leftLeg, clip, "bipedLeftLeg", time)
    }

    private fun turn(part: ModelPart, clip: Clip, bone: String, time: Float) {
        val rotation = clip.tracks["$bone.rotation"]?.at(time) ?: return
        part.xRot = -rotation[0] * DEGREES
        part.yRot = rotation[1] * DEGREES
        part.zRot = -rotation[2] * DEGREES
    }

    @JvmStatic
    fun root(entityId: Int, poseStack: PoseStack) {
        val (clip, time) = seconds(entityId) ?: return
        clip.tracks["bipedRig.position"]?.at(time)?.let {
            poseStack.translate(-it[0] / 16f, it[1] / 16f, it[2] / 16f)
        }
        clip.tracks["bipedRig.rotation"]?.at(time)?.let {
            poseStack.mulPose(Axis.XP.rotationDegrees(it[0]))
            poseStack.mulPose(Axis.YP.rotationDegrees(-it[1]))
            poseStack.mulPose(Axis.ZP.rotationDegrees(-it[2]))
        }
    }

    @JvmStatic
    fun hidesPhone(entityId: Int): Boolean {
        val (clip, time) = seconds(entityId) ?: return false
        return time >= clip.phoneGone
    }
}

package studio.sniffa.client.cinema

import com.google.gson.JsonParser
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.client.light.lamp.Lanterns
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.ModelPart
import studio.sniffa.net.payload.cinema.ScenePayload
import java.io.InputStreamReader

object SeekerScene {

    private const val TICK_NANOS = 50_000_000L
    private const val DEGREES = (Math.PI / 180.0).toFloat()
    private const val CAMERA_FAR = 3.6
    private const val CAMERA_NEAR = 2.3
    private const val CAMERA_SIDE_DEGREES = 22.0
    private const val CAMERA_HEIGHT = 1.35
    private const val SEATED_LOOK = 1.15
    private const val STANDING_LOOK = 1.55
    private const val FOLLOW_BEHIND = 3.0
    private const val FOLLOW_ABOVE = 1.9
    private const val FOLLOW_EYE_RATE = 1.8
    private const val FOLLOW_LOOK_RATE = 3.5
    private const val WALL_MARGIN = 0.3
    private const val GLOW_IN_SECONDS = 0.6f
    private const val GLOW_OUT_SECONDS = 0.3f
    private const val PHONE_UP = 1.25
    private const val PHONE_AHEAD = 0.42
    private const val GLOW_RANGE = 1.4f
    private const val GLOW_REACH = 0.9f
    private const val GLOW_OUTER = -0.2f
    private const val GLOW_INNER = 0.5f
    private const val GLOW_LIFT = 0.35f
    private const val GLOW_HAZE = 0.5f
    private val SCREEN = Vector3f(0.62f, 0.78f, 1f)
    private val CLIP = Vector3f(1f, 0.45f, 0.7f)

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

    private class Playing(val clip: Clip, val startedAt: Long) {
        var chair: Vec3? = null
        var facing: Float = 0f
        var eye: Vec3? = null
        var look: Vec3? = null
        var lastNanos: Long = 0L
    }

    private val clips = HashMap<String, Clip?>()
    private val playing = HashMap<Int, Playing>()

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE) { payload, _ -> start(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> playing.clear() }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { glowPhones() })
    }

    private fun glowPhones() {
        if (playing.isEmpty()) {
            return
        }
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        for (entityId in playing.keys.toList()) {
            val (clip, time) = seconds(entityId) ?: continue
            val strength = phoneLight(time, clip.phoneGone)
            if (strength <= 0f) {
                continue
            }
            val figure = level.getEntity(entityId) as? LivingEntity ?: continue
            val yaw = Math.toRadians(figure.getPreciseBodyRotation(partial).toDouble())
            val aheadX = -Math.sin(yaw)
            val aheadZ = Math.cos(yaw)
            val at = figure.getPosition(partial)
            val phone = Vec3(at.x + aheadX * PHONE_AHEAD, at.y + PHONE_UP, at.z + aheadZ * PHONE_AHEAD)
            val axis = Vector3f((-aheadX * 0.55).toFloat(), 0.83f, (-aheadZ * 0.55).toFloat()).normalize()
            val clipMix = (0.5f + 0.5f * kotlin.math.sin(time * 2.3f)) * 0.35f
            val flicker = 0.88f + 0.12f * kotlin.math.sin(time * 11f) * kotlin.math.sin(time * 3.7f)
            val tint = Vector3f(SCREEN).lerp(CLIP, clipMix).mul(strength * flicker)
            Lanterns.spot(phone, axis, GLOW_RANGE, GLOW_OUTER, GLOW_INNER, GLOW_REACH,
                Vector4f(tint.x, tint.y, tint.z, 1f), GLOW_LIFT * strength, GLOW_HAZE * strength)
        }
    }

    private fun phoneLight(time: Float, gone: Float): Float {
        if (time >= gone) {
            return 0f
        }
        val fadeIn = (time / GLOW_IN_SECONDS).coerceIn(0f, 1f)
        val fadeOut = ((gone - time) / GLOW_OUT_SECONDS).coerceIn(0f, 1f)
        return fadeIn * fadeOut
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
        if (time > scene.clip.length) {
            return null
        }
        return scene.clip to time.coerceAtLeast(0f)
    }

    @JvmStatic
    fun filming(): Boolean {
        val level = Minecraft.getInstance().level ?: return false
        playing.keys.removeIf { level.getEntity(it) == null && System.nanoTime() - playing[it]!!.startedAt > 2_000_000_000L }
        return playing.keys.any { level.getEntity(it) != null }
    }

    @JvmStatic
    fun camera(): DoubleArray? {
        val client = Minecraft.getInstance()
        val level = client.level ?: return null
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val entry = playing.entries.firstOrNull { level.getEntity(it.key) != null } ?: return null
        val scene = entry.value
        val figure = level.getEntity(entry.key) as? LivingEntity ?: return null
        val at = figure.getPosition(partial)
        val chair = scene.chair ?: at.also {
            scene.chair = it
            scene.facing = figure.getPreciseBodyRotation(partial)
        }
        val now = System.nanoTime()
        val dt = if (scene.lastNanos == 0L) 0.0 else ((now - scene.lastNanos) / 1.0e9).coerceIn(0.0, 0.1)
        scene.lastNanos = now
        val time = (now - scene.startedAt) / 1.0e9
        val length = scene.clip.length.toDouble()
        val wantEye: Vec3
        val wantLook: Vec3
        if (time <= length) {
            val progress = smooth((time / length).coerceIn(0.0, 1.0))
            val distance = CAMERA_FAR + (CAMERA_NEAR - CAMERA_FAR) * progress
            val angle = Math.toRadians(scene.facing + CAMERA_SIDE_DEGREES)
            wantEye = chair.add(-Math.sin(angle) * distance, CAMERA_HEIGHT, Math.cos(angle) * distance)
            val rise = smooth(((time - 6.4) / 1.4).coerceIn(0.0, 1.0))
            wantLook = at.add(0.0, SEATED_LOOK + (STANDING_LOOK - SEATED_LOOK) * rise, 0.0)
        } else {
            val heading = Math.toRadians(figure.getPreciseBodyRotation(partial).toDouble())
            wantEye = at.add(Math.sin(heading) * FOLLOW_BEHIND, FOLLOW_ABOVE, -Math.cos(heading) * FOLLOW_BEHIND)
            wantLook = at.add(0.0, STANDING_LOOK, 0.0)
        }
        val following = time > length
        val eye = scene.eye?.let { if (following) it.lerp(wantEye, 1.0 - Math.exp(-dt * FOLLOW_EYE_RATE)) else wantEye } ?: wantEye
        val look = scene.look?.let { if (following) it.lerp(wantLook, 1.0 - Math.exp(-dt * FOLLOW_LOOK_RATE)) else wantLook } ?: wantLook
        scene.eye = eye
        scene.look = look
        val safe = clear(figure, look, eye)
        val towards = look.subtract(safe)
        val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
        val yaw = Math.toDegrees(Math.atan2(-towards.x, towards.z))
        val pitch = -Math.toDegrees(Math.atan2(towards.y, flat))
        return doubleArrayOf(safe.x, safe.y, safe.z, yaw, pitch)
    }

    private fun clear(figure: LivingEntity, from: Vec3, to: Vec3): Vec3 {
        val hit = figure.level().clip(ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, figure))
        if (hit.type == HitResult.Type.MISS) {
            return to
        }
        val back = from.subtract(hit.location)
        val length = back.length()
        if (length < 1.0e-3) {
            return from
        }
        return hit.location.add(back.scale(Math.min(WALL_MARGIN, length) / length))
    }

    private fun smooth(value: Double): Double = value * value * (3.0 - 2.0 * value)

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

package studio.sniffa.hideandseek.client.light.lamp

import com.mojang.blaze3d.systems.RenderSystem
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.world.entity.HumanoidArm
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin
import studio.sniffa.hideandseek.client.winter.post.WinterPost

object Lanterns {

    private const val RANGE = 16f
    private const val MOST_LIT = 8
    private const val MOST_LIT_SLOW = 3
    private const val FADE_IN_MILLIS = 400L
    private const val FADE_OUT_MILLIS = 900L
    private const val LIFT_GAIN = 1.5f
    private const val GLOW_GAIN = 0.55f
    private const val SOURCE_ABOVE_HAND = 0.75
    private const val HAND_SIDE = 0.36
    private const val HAND_AHEAD = 0.08
    private const val HAND_LOW = 0.38
    private val WARM = Vector3f(1f, 0.66f, 0.34f)

    private class Glow(val until: Long, val started: Long)

    private val glows = HashMap<UUID, Glow>()
    private var seenLevel: ClientLevel? = null

    fun install() {
        LanternPasses.register()
        ClientTickEvents.END_CLIENT_TICK.register { client -> tick(client) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { forget() } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    fun accept(uuid: String, millis: Int) {
        val id = runCatching { UUID.fromString(uuid) }.getOrNull() ?: return
        watchLevel(Minecraft.getInstance())
        glows.remove(id)
        if (millis <= 0) return
        val now = System.currentTimeMillis()
        glows[id] = Glow(now + millis, now)
    }

    fun secondsLeft(): Int {
        val id = Minecraft.getInstance().player?.uuid ?: return 0
        val left = (glows[id]?.until ?: return 0) - System.currentTimeMillis()
        return if (left <= 0L) 0 else ((left + 999L) / 1000L).toInt()
    }

    fun forget() {
        glows.clear()
        seenLevel = null
    }

    private fun watchLevel(client: Minecraft) {
        val level = client.level
        if (level === seenLevel) return
        glows.clear()
        seenLevel = level
    }

    private fun tick(client: Minecraft) {
        watchLevel(client)
        if (glows.isEmpty()) return
        val now = System.currentTimeMillis()
        glows.values.removeIf { now >= it.until }
    }

    private fun own(player: Player): Boolean = player === Minecraft.getInstance().player

    private fun lampOf(player: Player, partial: Float): Vec3 {
        val at = player.getPosition(partial)
        val yaw = Math.toRadians(player.getPreciseBodyRotation(partial).toDouble())
        val side = if (player.mainArm == HumanoidArm.RIGHT) 1.0 else -1.0
        val handX = cos(yaw) * side
        val handZ = sin(yaw) * side
        val forwardX = -sin(yaw)
        val forwardZ = cos(yaw)
        return Vec3(at.x + handX * HAND_SIDE + forwardX * HAND_AHEAD, at.y + HAND_LOW, at.z + handZ * HAND_SIDE + forwardZ * HAND_AHEAD)
    }

    private fun strength(glow: Glow, now: Long): Float {
        val rise = ((now - glow.started) / FADE_IN_MILLIS.toFloat()).coerceIn(0f, 1f)
        val fall = ((glow.until - now) / FADE_OUT_MILLIS.toFloat()).coerceIn(0f, 1f)
        return rise * fall
    }

    private fun draw() {
        if (glows.isEmpty()) return
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        val camera = client.gameRenderer.mainCamera()
        val eye = camera.position()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val now = System.currentTimeMillis()
        val firstPerson = client.options.cameraType.isFirstPerson
        val zeroToOne = if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f

        val nearest = glows.entries
            .mapNotNull { (id, glow) -> level.getPlayerByUUID(id)?.let { it to glow } }
            .sortedBy { (player, _) -> player.distanceToSqr(eye) }
            .take(if (WinterPost.quality == WinterPost.Quality.HIGH) MOST_LIT else MOST_LIT_SLOW)
        for ((player, glow) in nearest) {
            val fade = strength(glow, now)
            if (fade <= 0.01f) continue
            val lamp = lampOf(player, partial)
            val source = lamp.add(0.0, SOURCE_ABOVE_HAND, 0.0)
            if (source.distanceTo(eye) > RANGE + client.options.renderDistance().get() * 16) continue
            val values = Matrix4f().zero()
            values.m00((source.x - eye.x).toFloat())
            values.m01((source.y - eye.y).toFloat())
            values.m02((source.z - eye.z).toFloat())
            values.m03(RANGE)
            values.m11(zeroToOne)
            val tint = Vector4f(WARM.x * fade, WARM.y * fade, WARM.z * fade, 1f)
            LanternPasses.lit(LanternPasses.LIFT, tint, Matrix4f(values).m10(LIFT_GAIN), colour, depth)
            LanternPasses.lit(LanternPasses.GLOW, tint, Matrix4f(values).m10(GLOW_GAIN), colour, depth)
            if (!(own(player) && firstPerson)) LanternPasses.halo(lamp, eye, WARM, fade, colour, depth)
        }
    }

    fun spot(source: Vec3, axis: Vector3f, range: Float, outerCos: Float, innerCos: Float, reach: Float, tint: Vector4f, lift: Float, glow: Float) {
        val client = Minecraft.getInstance()
        val eye = client.gameRenderer.mainCamera().position()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val zeroToOne = if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f
        val values = Matrix4f().zero()
        values.m00((source.x - eye.x).toFloat())
        values.m01((source.y - eye.y).toFloat())
        values.m02((source.z - eye.z).toFloat())
        values.m03(range)
        values.m11(zeroToOne)
        values.m12(innerCos)
        values.m13(reach)
        values.m20(axis.x)
        values.m21(axis.y)
        values.m22(axis.z)
        values.m23(outerCos)
        LanternPasses.lit(LanternPasses.LIFT, tint, Matrix4f(values).m10(lift), colour, depth)
        LanternPasses.lit(LanternPasses.GLOW, tint, Matrix4f(values).m10(glow), colour, depth)
    }
}

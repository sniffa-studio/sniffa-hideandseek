package studio.sniffa.hideandseek.client.cinema

import com.google.gson.JsonParser
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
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
import studio.sniffa.hideandseek.client.light.lamp.Lanterns
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import studio.sniffa.hideandseek.HideAndSeek
import net.minecraft.client.model.geom.ModelPart
import studio.sniffa.hideandseek.net.payload.cinema.ScenePayload
import java.io.InputStreamReader

object SeekerScene {

    private const val TICK_NANOS = 50_000_000L
    private const val TICK_SECONDS = 0.05f
    private const val DEGREES = (Math.PI / 180.0).toFloat()
    private const val OPEN_DISTANCE = 9.0
    private const val CLOSE_DISTANCE = 2.6
    private const val OPEN_HEIGHT = 2.8
    private const val CLOSE_HEIGHT = 1.4
    private const val OPEN_SIDE = 38.0
    private const val CLOSE_SIDE = 18.0
    private const val SEATED_LOOK = 1.15
    private const val STANDING_LOOK = 1.55
    private const val FOLLOW_DISTANCE = 3.4
    private const val FOLLOW_HEIGHT = 1.85
    private const val FOLLOW_SHOULDER = 14.0
    private const val ANGLE_RATE = 1.4
    private const val DISTANCE_RATE = 1.1
    private const val HEIGHT_RATE = 1.3
    private const val ANCHOR_RATE = 7.0
    private const val LOOK_RATE = 4.0
    private const val REVEAL_MILLIS = 6500L
    private const val OPEN_PUSH = 0.12
    private const val SWOOP_AT = 1.15
    private const val SWOOP_SECONDS = 0.95
    private const val HERO_TURN = 35.0
    private const val HERO_DISTANCE = 2.3
    private const val HERO_CLOSE = 1.8
    private const val HERO_HEIGHT = 0.55
    private const val HERO_RISE = 0.15
    private const val HERO_DRIFT = 8.0
    private const val HERO_LOOK = 1.65
    private const val FLASH_AT = 1.4
    private const val CLOSE_AT = 4.0
    private val CHORDS = arrayOf(
        intArrayOf(-1, -1, 2, 6, 11),
        intArrayOf(-5, -5, -1, 2, 7),
        intArrayOf(2, -10, -6, -3, 2),
        intArrayOf(-3, -3, 1, 4, 9),
    )
    private val ARPEGGIO = intArrayOf(1, 3, 2, 4)
    private val RISER_SCALE = intArrayOf(-11, -10, -8, -6, -5, -3, -1, 1, 2, 4, 6, 7, 9, 11)
    private const val STEP_TICKS = 14L
    private const val SCORE_VOLUME = 0.42f
    private const val BASS_VOLUME = 0.55f
    private const val FLUTE_VOLUME = 0.14f
    private const val SCORE_FADE_SECONDS = 1.6
    private const val F_MINOR = -1
    private val ECHO_SECONDS = doubleArrayOf(0.42, 0.84, 1.3, 1.85)
    private val ECHO_VOLUMES = floatArrayOf(0.6f, 0.4f, 0.26f, 0.15f)
    private const val HEART_SLOW_NANOS = 900_000_000.0
    private const val HEART_FAST_NANOS = 330_000_000.0
    private const val PHONE_VOLUME = 0.6f
    private const val TEARS_FROM = 1.5f
    private const val TEARS_UNTIL_BEFORE_PHONE = 0.3f
    private const val SNIFF_EVERY_TICKS = 52L
    private const val STREAK_GROW_SECONDS = 1.8f
    private const val DROP_EVERY_SECONDS = 1.3f
    private const val DROP_FALL_SECONDS = 0.55f
    private const val SOB_RATE = 15f
    private const val SOB_SHAKE = 0.035f
    private const val SAD_HEAD = 0.52f
    private const val SAD_BODY = 0.1f
    private const val SAD_ARMS = 0.35f
    private const val SAD_LEGS = 0.7f
    private const val LOOK_UP_FROM = 0.55
    private const val STAND_AFTER_PHONE = 0.2
    private const val BUBBLE_FROM = 1.2f
    private const val BUBBLE_GONE_BEFORE = 0.4f
    private const val BUBBLE_FADE_SECONDS = 0.35f
    private const val BUBBLE_FADE_IN_SECONDS = 0.12f
    private val PHONE_SOUND: SoundEvent = SoundEvent.createVariableRangeEvent(HideAndSeek.id("intro.phone"))
    private const val RISER_SILENCE = 0.88
    private const val TAPE_FROM = 0.55
    private const val TAPE_DROP = 0.45
    private const val RISER_SLOW_NANOS = 220_000_000.0
    private const val RISER_FAST_NANOS = 45_000_000.0
    private const val CLOSE_FROM = 0.95
    private const val CLOSE_TO = 0.78
    private const val CLOSE_EYE = 1.62
    private const val WALL_MARGIN = 0.3
    private const val CAMERA_RADIUS = 0.22
    private const val REACH_BACK_RATE = 1.2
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

    private const val FIGURE_LOAD_NANOS = 40_000_000_000L

    private class Clip(val length: Float, val phoneGone: Float, val tracks: Map<String, Track>)

    private class Playing(val clip: Clip, val startedAt: Long, val cameraStart: Vec3?) {
        var chair: Vec3? = null
        var facing: Float = 0f
        var anchor: Vec3? = null
        var angle: Double = Double.NaN
        var distance: Double = 0.0
        var height: Double = 0.0
        var look: Double = 0.0
        var reach: Double = Double.NaN
        var revealAt: Long = 0L
        var revealFrom: Vec3? = null
        var revealClip: Clip? = null
        var cues: Int = 0
        var note: Int = 0
        var noteAt: Long = 4L
        var resolved: Boolean = false
        var riserAt: Long = 0L
        var riserNanos: Long = 0L
        var riserStep: Long = 0L
        var hummed: Boolean = false
        var echoes: Int = 0
        var heartStep: Long = 0L
        var lastNanos: Long = 0L
    }

    private val clips = HashMap<String, Clip?>()
    private val playing = HashMap<Int, Playing>()

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE) { payload, _ -> start(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> playing.clear() }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { glowPhones() })
        ClientTickEvents.END_CLIENT_TICK.register {
            music()
            cry()
        }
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
        if (payload.scene.startsWith("reveal:")) {
            reveal(payload)
            return
        }
        if (payload.scene.startsWith("riser:")) {
            val scene = playing[payload.entityId] ?: return
            val ticks = payload.scene.removePrefix("riser:").toLongOrNull() ?: return
            scene.riserAt = System.nanoTime()
            scene.riserNanos = ticks.coerceAtLeast(10L) * TICK_NANOS
            return
        }
        if (payload.scene.startsWith("hold:")) {
            hold(payload)
            return
        }
        val clip = clips.getOrPut(payload.scene) { load(payload.scene) } ?: return
        playing[payload.entityId] = Playing(clip, System.nanoTime() - payload.elapsedTicks * TICK_NANOS, payload.cameraStart)
        Cinema.sceneBars()
        if (clip.phoneGone < Float.MAX_VALUE && payload.elapsedTicks * TICK_SECONDS < clip.phoneGone) {
            Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(PHONE_SOUND, 1f, PHONE_VOLUME))
        }
    }

    private fun reveal(payload: ScenePayload) {
        val scene = playing[payload.entityId] ?: return
        val figure = Minecraft.getInstance().level?.getEntity(payload.entityId) as? LivingEntity ?: return
        scene.revealAt = System.nanoTime()
        scene.revealFrom = payload.cameraStart
        scene.revealClip = clips.getOrPut("seeker_reveal") { load("seeker_reveal") }
        scene.reach = Double.NaN
        Cinema.sceneReveal(figure.position(), figure.yBodyRot, payload.scene.removePrefix("reveal:"), REVEAL_MILLIS)
    }

    private fun music() {
        if (playing.isEmpty()) {
            return
        }
        val level = Minecraft.getInstance().level ?: return
        val sounds = Minecraft.getInstance().soundManager
        for ((entityId, scene) in playing) {
            if (level.getEntity(entityId) == null) {
                continue
            }
            if (scene.revealAt != 0L) {
                val after = (System.nanoTime() - scene.revealAt) / 1.0e9
                while (scene.echoes < ECHO_SECONDS.size && after >= ECHO_SECONDS[scene.echoes]) {
                    val level = ECHO_VOLUMES[scene.echoes]
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, level))
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR), level))
                    scene.echoes++
                }
                if (!scene.resolved) {
                    scene.resolved = true
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_SONIC_BOOM, 0.5f, 0.35f))
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, 1f))
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR), 0.9f))
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR + 7), 0.5f))
                    for (tone in intArrayOf(F_MINOR, 2, 6)) {
                        sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(tone), 0.4f))
                    }
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 0.9f, 0.45f))
                }
                continue
            }
            val rise = if (scene.riserAt == 0L) -1.0 else ((System.nanoTime() - scene.riserAt).toDouble() / scene.riserNanos).coerceIn(0.0, 1.0)
            if (rise >= 0.0) {
                riser(scene, rise, sounds)
            }
            if (rise >= RISER_SILENCE) {
                continue
            }
            if ((System.nanoTime() - scene.startedAt) / 1.0e9 < scene.clip.phoneGone) {
                continue
            }
            val tape = if (rise < TAPE_FROM) 1.0 else 1.0 - TAPE_DROP * smooth((rise - TAPE_FROM) / (RISER_SILENCE - TAPE_FROM))
            val outro = if (rise <= 0.0) 1.0 else 1.0 - smooth((rise / (RISER_SILENCE - 0.08)).coerceIn(0.0, 1.0))
            val since = (System.nanoTime() - scene.startedAt) / 1.0e9 - scene.clip.phoneGone
            val fade = smooth((since / SCORE_FADE_SECONDS).coerceIn(0.0, 1.0)) * outro
            val ticks = (System.nanoTime() - scene.startedAt) / TICK_NANOS
            if (ticks - scene.noteAt > 20) {
                scene.noteAt = ticks
            }
            while (ticks >= scene.noteAt) {
                val chord = CHORDS[(scene.note / ARPEGGIO.size) % CHORDS.size]
                val step = scene.note % ARPEGGIO.size
                val volume = (SCORE_VOLUME * fade * tape).toFloat()
                val bend = tape.toFloat()
                if (step == 0) {
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(chord[0]) * bend, (BASS_VOLUME * fade * tape).toFloat()))
                    sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_FLUTE.value(), pitch(chord[3]) * bend, (FLUTE_VOLUME * fade * tape).toFloat()))
                }
                sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(chord[ARPEGGIO[step]]) * bend, volume))
                scene.note++
                scene.noteAt += Math.round(STEP_TICKS / tape)
            }
        }
    }

    private fun riser(scene: Playing, rise: Double, sounds: net.minecraft.client.sounds.SoundManager) {
        if (rise >= RISER_SILENCE) {
            return
        }
        if (!scene.hummed && rise >= 0.2) {
            scene.hummed = true
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_AMBIENT, 0.5f, 0.9f))
        }
        val now = System.nanoTime()
        val beat = (HEART_SLOW_NANOS + (HEART_FAST_NANOS - HEART_SLOW_NANOS) * rise).toLong()
        if (now - scene.heartStep >= beat) {
            scene.heartStep = now
            val thump = (0.25 + 0.45 * rise).toFloat()
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, thump))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR), thump * 0.6f))
        }
        val gap = (RISER_SLOW_NANOS + (RISER_FAST_NANOS - RISER_SLOW_NANOS) * rise).toLong()
        if (now - scene.riserStep < gap) {
            return
        }
        scene.riserStep = now
        val tone = RISER_SCALE[(rise * (RISER_SCALE.size - 1)).toInt().coerceIn(0, RISER_SCALE.size - 1)]
        val volume = (0.1 + 0.32 * rise).toFloat()
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(tone), volume))
        if (rise > 0.6) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitch(tone), volume * 0.3f))
        }
    }

    private fun pitch(semitone: Int): Float = Math.pow(2.0, semitone / 12.0).toFloat()

    private fun hold(payload: ScenePayload) {
        val seconds = payload.scene.removePrefix("hold:").toLongOrNull() ?: return
        val seeker = Minecraft.getInstance().level?.getEntity(payload.entityId) ?: return
        PedestalFrames.begin(listOf(PedestalFrames.Frame(seeker.position(), PedestalFrames.SEEKER_RED, 0L)), seconds * 1000L)
    }

    private fun cue(scene: Playing, shot: Double) {
        fun once(bit: Int, at: Double, play: () -> Unit) {
            if (shot >= at && scene.cues and bit == 0) {
                scene.cues = scene.cues or bit
                play()
            }
        }
        val sounds = Minecraft.getInstance().soundManager
        once(1, 0.0) { sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 0.6f, 0.5f)) }
        once(2, SWOOP_AT) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_SWEEP, 0.55f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.7f, 0.5f))
        }
        once(4, FLASH_AT) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_SONIC_BOOM, 1.3f, 0.35f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 0.8f, 0.8f))
        }
        once(8, CLOSE_AT) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.ILLUSIONER_CAST_SPELL, 1.3f, 0.4f))
        }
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
        val level = Minecraft.getInstance().level ?: return false.also { fovShift = 0f }
        playing.keys.removeIf { level.getEntity(it) == null && System.nanoTime() - playing[it]!!.startedAt > FIGURE_LOAD_NANOS }
        return playing.entries.any { level.getEntity(it.key) != null && !revealDone(it.value) }
    }

    class Bubble(val x: Double, val y: Double, val z: Double, val yaw: Float, val shown: Float, val fade: Float)

    fun bubbles(): List<Bubble> {
        if (playing.isEmpty()) return emptyList()
        val client = Minecraft.getInstance()
        val level = client.level ?: return emptyList()
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val now = System.nanoTime()
        val found = ArrayList<Bubble>()
        for ((entityId, scene) in playing) {
            val phoneGone = scene.clip.phoneGone
            if (phoneGone == Float.MAX_VALUE) continue
            val time = ((now - scene.startedAt) / 1.0e9).toFloat()
            val shown = time - BUBBLE_FROM
            val until = phoneGone - BUBBLE_GONE_BEFORE
            if (shown <= 0f || time >= until) continue
            val figure = level.getEntity(entityId) as? LivingEntity ?: continue
            val eyes = figure.getEyePosition(partial)
            val fade = minOf(1f, (until - time) / BUBBLE_FADE_SECONDS, shown / BUBBLE_FADE_IN_SECONDS)
            found.add(Bubble(eyes.x, eyes.y, eyes.z, figure.yBodyRot, shown, fade.coerceIn(0f, 1f)))
        }
        return found
    }

    @JvmStatic
    fun camera(): DoubleArray? {
        val client = Minecraft.getInstance()
        val level = client.level ?: return null
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val entry = playing.entries.firstOrNull { level.getEntity(it.key) != null && !revealDone(it.value) } ?: return null
        val scene = entry.value
        val figure = level.getEntity(entry.key) as? LivingEntity ?: return null
        val at = figure.getPosition(partial)
        val revealFrom = scene.revealFrom
        if (scene.revealAt != 0L && revealFrom != null) {
            val now = System.nanoTime()
            val dt = if (scene.lastNanos == 0L) 0.0 else ((now - scene.lastNanos) / 1.0e9).coerceIn(0.0, 0.1)
            scene.lastNanos = now
            val shot = (now - scene.revealAt) / 1.0e9
            val head = at.add(0.0, HERO_LOOK, 0.0)
            val startOffset = revealFrom.subtract(at)
            val startAngle = Math.toDegrees(Math.atan2(-startOffset.x, startOffset.z))
            val pushed = revealFrom.lerp(head, OPEN_PUSH * smooth((shot / SWOOP_AT).coerceIn(0.0, 1.0)))
            cue(scene, shot)
            val eye = if (shot >= CLOSE_AT) {
                val facing = Math.toRadians(figure.getPreciseBodyRotation(partial).toDouble())
                val close = CLOSE_FROM + (CLOSE_TO - CLOSE_FROM) * smooth(((shot - CLOSE_AT) / (REVEAL_MILLIS / 1000.0 - CLOSE_AT)).coerceIn(0.0, 1.0))
                at.add(-Math.sin(facing) * close, CLOSE_EYE, Math.cos(facing) * close)
            } else if (shot < SWOOP_AT) {
                pushed
            } else {
                val from = revealFrom.lerp(head, OPEN_PUSH).subtract(at)
                val fromAngle = Math.toDegrees(Math.atan2(-from.x, from.z))
                val fromDistance = Math.sqrt(from.x * from.x + from.z * from.z)
                val heroAngle = startAngle + HERO_TURN
                val swoop = cubic(((shot - SWOOP_AT) / SWOOP_SECONDS).coerceIn(0.0, 1.0))
                val settle = smooth(((shot - SWOOP_AT - SWOOP_SECONDS) / (REVEAL_MILLIS / 1000.0 - SWOOP_AT - SWOOP_SECONDS)).coerceIn(0.0, 1.0))
                val angle = fromAngle + wrap(heroAngle - fromAngle) * swoop + HERO_DRIFT * settle
                val distance = fromDistance + (HERO_DISTANCE - fromDistance) * swoop + (HERO_CLOSE - HERO_DISTANCE) * settle
                val height = from.y + (HERO_HEIGHT - from.y) * swoop + HERO_RISE * settle
                val radians = Math.toRadians(angle)
                at.add(-Math.sin(radians) * distance, height, Math.cos(radians) * distance)
            }
            fovShift = heroFov(shot).toFloat()
            if (shot >= CLOSE_AT && scene.cues and 16 == 0) {
                scene.cues = scene.cues or 16
                scene.reach = Double.NaN
            }
            val safe = steady(scene, figure, head, eye, dt)
            val towards = head.subtract(safe)
            val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
            return doubleArrayOf(safe.x, safe.y, safe.z, Math.toDegrees(Math.atan2(-towards.x, towards.z)), -Math.toDegrees(Math.atan2(towards.y, flat)))
        }
        fovShift = 0f
        val chair = scene.chair ?: at.also {
            scene.chair = it
            scene.facing = figure.getPreciseBodyRotation(partial)
        }
        val now = System.nanoTime()
        val dt = if (scene.lastNanos == 0L) 0.0 else ((now - scene.lastNanos) / 1.0e9).coerceIn(0.0, 0.1)
        scene.lastNanos = now
        val time = (now - scene.startedAt) / 1.0e9
        val length = scene.clip.length.toDouble()
        val seated = time <= length
        val wantAngle: Double
        val wantDistance: Double
        val wantHeight: Double
        val wantLook: Double
        if (seated) {
            val progress = smooth((time / length).coerceIn(0.0, 1.0))
            wantAngle = scene.facing + OPEN_SIDE + (CLOSE_SIDE - OPEN_SIDE) * progress
            wantDistance = OPEN_DISTANCE + (CLOSE_DISTANCE - OPEN_DISTANCE) * progress
            wantHeight = OPEN_HEIGHT + (CLOSE_HEIGHT - OPEN_HEIGHT) * progress
            val rise = smooth(((time - scene.clip.phoneGone - STAND_AFTER_PHONE) / 1.4).coerceIn(0.0, 1.0))
            wantLook = SEATED_LOOK + (STANDING_LOOK - SEATED_LOOK) * rise
        } else {
            wantAngle = figure.getPreciseBodyRotation(partial) + 180.0 + FOLLOW_SHOULDER
            wantDistance = FOLLOW_DISTANCE
            wantHeight = FOLLOW_HEIGHT
            wantLook = STANDING_LOOK
        }
        val wantAnchor = if (seated) chair else at
        if (scene.angle.isNaN()) {
            scene.angle = wantAngle
            scene.distance = wantDistance
            scene.height = wantHeight
            scene.look = wantLook
            scene.anchor = wantAnchor
        } else if (seated) {
            scene.angle = wantAngle
            scene.distance = wantDistance
            scene.height = wantHeight
            scene.look = wantLook
            scene.anchor = wantAnchor
        } else {
            scene.angle += wrap(wantAngle - scene.angle) * ease(dt, ANGLE_RATE)
            scene.distance += (wantDistance - scene.distance) * ease(dt, DISTANCE_RATE)
            scene.height += (wantHeight - scene.height) * ease(dt, HEIGHT_RATE)
            scene.look += (wantLook - scene.look) * ease(dt, LOOK_RATE)
            scene.anchor = scene.anchor!!.lerp(wantAnchor, ease(dt, ANCHOR_RATE))
        }
        val anchor = scene.anchor!!
        val radians = Math.toRadians(scene.angle)
        val orbit = anchor.add(-Math.sin(radians) * scene.distance, scene.height, Math.cos(radians) * scene.distance)
        val start = scene.cameraStart
        val eye = if (seated && start != null) {
            start.lerp(orbit, smooth(smooth((time / length).coerceIn(0.0, 1.0))))
        } else {
            orbit
        }
        val target = (if (seated) at else anchor).add(0.0, scene.look, 0.0)
        val safe = steady(scene, figure, target, eye, dt)
        val towards = target.subtract(safe)
        val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
        val yaw = Math.toDegrees(Math.atan2(-towards.x, towards.z))
        val pitch = -Math.toDegrees(Math.atan2(towards.y, flat))
        return doubleArrayOf(safe.x, safe.y, safe.z, yaw, pitch)
    }

    private fun cubic(value: Double): Double =
        if (value < 0.5) 4.0 * value * value * value else 1.0 - Math.pow(-2.0 * value + 2.0, 3.0) / 2.0

    private fun heroFov(shot: Double): Double {
        val end = REVEAL_MILLIS / 1000.0
        return when {
            shot < SWOOP_AT -> 0.0
            shot < FLASH_AT -> 12.0 * smooth((shot - SWOOP_AT) / (FLASH_AT - SWOOP_AT))
            shot < FLASH_AT + 0.12 -> 12.0 + (-14.0 - 12.0) * smooth((shot - FLASH_AT) / 0.12)
            shot < FLASH_AT + 1.2 -> -14.0 + 8.0 * smooth((shot - FLASH_AT - 0.12) / 1.08)
            shot < CLOSE_AT -> -6.0
            shot < end - 0.5 -> -10.0
            else -> -10.0 * (1.0 - smooth(((shot - end + 0.5) / 0.5).coerceIn(0.0, 1.0)))
        }
    }

    private fun revealDone(scene: Playing): Boolean =
        scene.revealAt != 0L && System.nanoTime() - scene.revealAt > REVEAL_MILLIS * 1_000_000L

    private fun wrap(degrees: Double): Double = ((degrees % 360.0) + 540.0) % 360.0 - 180.0

    private fun ease(dt: Double, rate: Double): Double = 1.0 - Math.exp(-dt * rate)

    private fun steady(scene: Playing, figure: LivingEntity, target: Vec3, eye: Vec3, dt: Double): Vec3 {
        val offset = eye.subtract(target)
        val wanted = offset.length()
        if (wanted < 1.0e-3) {
            return eye
        }
        val direction = offset.scale(1.0 / wanted)
        val side = direction.cross(Vec3(0.0, 1.0, 0.0)).let { if (it.lengthSqr() < 1.0e-6) Vec3(1.0, 0.0, 0.0) else it.normalize() }
        val up = side.cross(direction).normalize()
        var free = wanted
        for (shift in listOf(Vec3.ZERO, side.scale(CAMERA_RADIUS), side.scale(-CAMERA_RADIUS), up.scale(CAMERA_RADIUS), up.scale(-CAMERA_RADIUS))) {
            val from = target.add(shift)
            val reached = clear(figure, from, from.add(offset)).subtract(from).length()
            if (shift != Vec3.ZERO && reached < 0.05) {
                continue
            }
            free = Math.min(free, reached)
        }
        val reach = scene.reach
        scene.reach = when {
            reach.isNaN() || free < reach -> free
            else -> reach + (free - reach) * ease(dt, REACH_BACK_RATE)
        }
        return target.add(direction.scale(Math.min(wanted, scene.reach)))
    }

    private fun clear(figure: LivingEntity, from: Vec3, to: Vec3): Vec3 {
        val hit = figure.level().clip(ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, figure))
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

    private fun posing(entityId: Int): Pair<Clip, Float>? {
        val scene = playing[entityId] ?: return null
        val reveal = scene.revealClip
        if (scene.revealAt != 0L && reveal != null) {
            val time = ((System.nanoTime() - scene.revealAt) / 1.0e9f).coerceIn(0f, reveal.length)
            return reveal to time
        }
        return seconds(entityId)
    }

    @JvmStatic
    fun fovOffset(): Float = fovShift

    @Volatile
    private var fovShift = 0f

    private fun cry() {
        if (playing.isEmpty()) return
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        if (client.isPaused) return
        for ((entityId, scene) in playing) {
            val phoneGone = scene.clip.phoneGone
            if (phoneGone == Float.MAX_VALUE) continue
            val time = ((System.nanoTime() - scene.startedAt) / 1.0e9).toFloat()
            if (time < TEARS_FROM || time > phoneGone - TEARS_UNTIL_BEFORE_PHONE) continue
            if (level.getEntity(entityId) == null) continue
            val tick = level.gameTime
            if (tick % SNIFF_EVERY_TICKS == 0L) {
                client.soundManager.play(SimpleSoundInstance.forUI(SoundEvents.FOX_SNIFF, 1.25f, 0.3f))
            }
        }
    }

    class Tears(val streak: Float, val dropSide: Int, val drop: Float)

    @JvmStatic
    fun tears(entityId: Int): Tears? {
        val scene = playing[entityId] ?: return null
        if (scene.revealAt != 0L) return null
        val phoneGone = scene.clip.phoneGone
        if (phoneGone == Float.MAX_VALUE) return null
        val time = ((System.nanoTime() - scene.startedAt) / 1.0e9).toFloat()
        val until = phoneGone - TEARS_UNTIL_BEFORE_PHONE
        if (time < TEARS_FROM || time > until) return null
        val crying = time - TEARS_FROM
        val streak = (crying / STREAK_GROW_SECONDS).coerceIn(0f, 1f)
        val cycle = crying / DROP_EVERY_SECONDS
        val side = if (cycle.toInt() % 2 == 0) 1 else -1
        val fall = ((cycle - cycle.toInt()) * DROP_EVERY_SECONDS / DROP_FALL_SECONDS)
        val drop = if (streak >= 1f && fall < 1f) fall else -1f
        return Tears(streak, side, drop)
    }

    private fun sadWalk(model: HumanoidModel<*>, entityId: Int) {
        val scene = playing[entityId] ?: return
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

    private fun sob(model: HumanoidModel<*>, clip: Clip, time: Float) {
        if (clip.phoneGone == Float.MAX_VALUE || time < TEARS_FROM || time > clip.phoneGone - TEARS_UNTIL_BEFORE_PHONE) return
        val wave = Math.sin(time * SOB_RATE.toDouble()).toFloat()
        val bursts = Math.max(0.0, Math.sin(time * 1.9)).toFloat()
        val shake = SOB_SHAKE * wave * bursts
        model.body.zRot += shake
        model.rightArm.zRot += shake
        model.leftArm.zRot += shake
        model.head.zRot += shake * 0.6f
    }

    @JvmStatic
    fun pose(model: HumanoidModel<*>, entityId: Int) {
        val posed = posing(entityId)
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
        if (playing[entityId]?.revealAt == 0L) {
            sob(model, clip, time)
        }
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

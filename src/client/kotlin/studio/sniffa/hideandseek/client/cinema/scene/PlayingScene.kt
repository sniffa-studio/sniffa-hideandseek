package studio.sniffa.hideandseek.client.cinema.scene

import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.scene.pose.SceneClip

class PlayingScene(val clip: SceneClip, val startedAt: Long, val cameraStart: Vec3?) {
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
    var revealClip: SceneClip? = null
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

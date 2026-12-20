package studio.sniffa.hideandseek.client.prop

import com.geckolib.animatable.GeoAnimatable
import com.geckolib.animatable.instance.AnimatableInstanceCache
import com.geckolib.animatable.manager.AnimatableManager
import com.geckolib.animation.AnimationController
import com.geckolib.animation.RawAnimation
import com.geckolib.animation.state.AnimationTest
import com.geckolib.util.GeckoLibUtil
import studio.sniffa.hideandseek.prop.PropKind

class Prop(
    val kind: PropKind,
    var x: Double,
    var y: Double,
    var z: Double,
    var yaw: Float,
    seconds: Double,
) : GeoAnimatable {

    private var lifetime: Double = seconds

    var placed = false

    var outlinePass = false

    var moving = false

    var steered = false

    var lastX = Double.NaN

    var lastZ = Double.NaN

    var movedAt = 0L

    var steeredAt = 0L

    var lastFrameNanos = 0L

    var lastSparkleNanos = 0L

    var headYaw = 0f

    var headPitch = 0f

    private val placedAt = System.currentTimeMillis()

    private val cache: AnimatableInstanceCache = GeckoLibUtil.createInstanceCache(this)

    val age: Double get() = (System.currentTimeMillis() - placedAt) / 1000.0

    fun alive(): Boolean = age < lifetime

    fun endSoon() {
        lifetime = minOf(lifetime, age + PropKind.RETRACT_SECONDS)
    }

    private val retracting: Boolean
        get() = kind.retractAnimation != null && age >= lifetime - PropKind.RETRACT_SECONDS

    private val restless: Boolean
        get() = kind.restlessAnimation != null && age >= lifetime - PropKind.RETRACT_SECONDS - PropKind.RESTLESS_SECONDS

    override fun registerControllers(controllers: AnimatableManager.ControllerRegistrar) {
        val opening = RawAnimation.begin()
        kind.deployAnimation?.let { opening.thenPlay(it) }
        kind.idleAnimation?.let { opening.thenLoop(it) }

        val closing = kind.retractAnimation?.let { RawAnimation.begin().thenPlayAndHold(it) }

        val shaking = kind.restlessAnimation?.let { RawAnimation.begin().thenLoop(it) }

        val walking = kind.idleAnimation?.let { RawAnimation.begin().thenLoop(it) }
        val standing = RawAnimation.begin().thenLoop("animation.${kind.id}.stand")
        val deploySeconds = if (kind.deployAnimation != null) DEPLOY_SECONDS else 0.0

        controllers.add(
            AnimationController<Prop>(CONTROLLER, if (kind.hidesWearer) BLEND_TICKS else 0) { test: AnimationTest<Prop> ->
                test.setAndContinue(
                    when {
                        retracting && closing != null -> closing
                        restless && shaking != null -> shaking
                        !kind.hidesWearer || age < deploySeconds -> opening
                        moving && walking != null -> walking
                        else -> standing
                    }
                )
            }
        )
    }

    override fun getAnimatableInstanceCache(): AnimatableInstanceCache = cache

    private companion object {
        const val CONTROLLER = "prop"

        const val BLEND_TICKS = 5

        const val DEPLOY_SECONDS = 0.4

    }
}

package studio.sniffa.hideandseek.client.voucher.glow

import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.Display
import studio.sniffa.hideandseek.client.voucher.VoucherCard
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object VoucherTracker {

    const val LIFT = 0.6
    const val SHOWN_WITHIN = 32.0
    private const val SCAN_EVERY_TICKS = 10
    private const val SPARKLE_REACH = 0.3

    val cards = HashMap<Int, Pair<Display.ItemDisplay, VoucherCard>>()
    private var ticks = 0

    private fun cardOf(model: Identifier?): VoucherCard? = VoucherCard.entries.firstOrNull { it.model == model }

    fun tick(client: Minecraft) {
        val level = client.level
        if (level == null) {
            cards.clear()
            return
        }
        if (++ticks % SCAN_EVERY_TICKS == 0) scan(level)
        cards.values.removeIf { (display, _) -> display.isRemoved }
        if (cards.isEmpty()) return
        if (client.isPaused) return
        val camera = client.gameRenderer.mainCamera().position()
        val random = level.random
        for ((display, card) in cards.values) {
            val at = display.position()
            if (camera.distanceToSqr(at.x, at.y + LIFT, at.z) > SHOWN_WITHIN * SHOWN_WITHIN) continue
            if (random.nextFloat() >= card.sparkle) continue
            val angle = random.nextDouble() * Math.PI * 2
            val reach = SPARKLE_REACH * sqrt(random.nextDouble())
            val x = at.x + cos(angle) * reach
            val y = at.y + LIFT + (random.nextDouble() - 0.5) * 0.4
            val z = at.z + sin(angle) * reach
            level.addParticle(DustParticleOptions(card.glow, card.dust), x, y, z, 0.0, 0.01, 0.0)
        }
    }

    private fun scan(level: ClientLevel) {
        val seen = HashSet<Int>()
        for (entity in level.entitiesForRendering()) {
            if (entity !is Display.ItemDisplay) continue
            val stack = entity.itemRenderState()?.itemStack() ?: continue
            val card = cardOf(stack.get(DataComponents.ITEM_MODEL)) ?: continue
            seen += entity.id
            cards[entity.id] = entity to card
        }
        cards.keys.retainAll(seen)
    }
}

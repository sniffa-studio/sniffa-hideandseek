package studio.sniffa.hideandseek.client.voucher.glow

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.Display
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.voucher.VoucherCard
import studio.sniffa.hideandseek.client.voucher.VoucherTracker.LIFT
import studio.sniffa.hideandseek.client.voucher.VoucherTracker.SHOWN_WITHIN
import kotlin.math.cos
import kotlin.math.sin

object VoucherSparkles {

    private const val ORBIT_RADIUS = 0.34f
    private const val ORBIT_SIZE = 0.045f
    private const val ORBIT_SECONDS = 5.0
    private const val TWINKLE_EVERY = 2.6
    private const val TWINKLE_FOR = 0.55
    private const val TWINKLE_SIZE = 0.085f

    fun draw(client: Minecraft, shown: List<Pair<Display.ItemDisplay, VoucherCard>>, camera: Vec3, partial: Float) {
        val seconds = ((client.level?.gameTime ?: 0L) + partial) / 20.0
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        val most = shown.sumOf { it.second.orbiters + 1 }
        var quads = 0
        ByteBufferBuilder(format.vertexSize * 4 * most).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for ((display, card) in shown) {
                val at = display.getPosition(partial)
                if (camera.distanceToSqr(at.x, at.y + LIFT, at.z) > SHOWN_WITHIN * SHOWN_WITHIN) continue
                val cx = (at.x - camera.x).toFloat()
                val cy = (at.y + LIFT - camera.y).toFloat()
                val cz = (at.z - camera.z).toFloat()
                val r = ((card.glow shr 16) and 0xFF) / 255f
                val g = ((card.glow shr 8) and 0xFF) / 255f
                val b = (card.glow and 0xFF) / 255f
                val own = display.id * 0.37
                for (i in 0 until card.orbiters) {
                    val angle = (seconds / ORBIT_SECONDS + i.toDouble() / card.orbiters + own) * Math.PI * 2
                    val x = cx + (cos(angle) * ORBIT_RADIUS).toFloat()
                    val y = cy + (sin(angle * 1.7 + i) * 0.1).toFloat()
                    val z = cz + (sin(angle) * ORBIT_RADIUS).toFloat()
                    val twinkle = (0.55 + 0.45 * sin(seconds * 5.3 + i * 2.1 + own)).toFloat() * card.bright
                    VoucherPasses.quad(builder, x, y, z, ORBIT_SIZE, 0.75f + 0.25f * r, 0.75f + 0.25f * g, 0.75f + 0.25f * b, twinkle)
                    quads++
                }
                if (card == VoucherCard.FIFTEEN) {
                    quads += addTwinkle(builder, display.id, cx, cy, cz, seconds, own)
                }
            }
            if (quads == 0) return
            builder.buildOrThrow().use { mesh ->
                RenderSystem.getDevice().createBuffer({ "sniffa voucher sparkles" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()).use { vertices ->
                    VoucherPasses.pass(client, VoucherPasses.SPARKLES, vertices, quads * 6)
                }
            }
        }
    }

    private fun addTwinkle(builder: BufferBuilder, id: Int, cx: Float, cy: Float, cz: Float, seconds: Double, own: Double): Int {
        val cycle = seconds / TWINKLE_EVERY + own
        val into = (cycle - kotlin.math.floor(cycle)) * TWINKLE_EVERY
        if (into < TWINKLE_FOR) {
            val seed = kotlin.math.floor(cycle).toInt() * 7919 + id
            val spot = ((seed * 0.61803398875) % 1.0) * Math.PI * 2
            val life = (into / TWINKLE_FOR).toFloat()
            val grow = sin(life * Math.PI).toFloat()
            val x = cx + (cos(spot) * 0.22).toFloat()
            val y = cy + 0.12f + ((seed % 5) - 2) * 0.03f
            val z = cz + (sin(spot) * 0.22).toFloat()
            VoucherPasses.quad(builder, x, y, z, TWINKLE_SIZE * grow, 1f, 0.92f, 0.85f, 1.3f * grow)
            return 1
        }
        return 0
    }
}

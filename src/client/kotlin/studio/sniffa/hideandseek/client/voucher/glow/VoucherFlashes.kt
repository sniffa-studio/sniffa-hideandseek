package studio.sniffa.hideandseek.client.voucher.glow

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.Minecraft
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.voucher.VoucherCard

object VoucherFlashes {

    private const val FLASH_TICKS = 9f

    private class Flash(val x: Double, val y: Double, val z: Double, val card: VoucherCard, val start: Long)

    private val flashes = ArrayList<Flash>()

    fun flash(euros: Int, x: Double, y: Double, z: Double) {
        val card = VoucherCard.entries.firstOrNull { it.code == euros } ?: return
        val level = Minecraft.getInstance().level ?: return
        flashes += Flash(x, y, z, card, level.gameTime)
    }

    fun clear() {
        flashes.clear()
    }

    fun draw(client: Minecraft, camera: Vec3, partial: Float) {
        if (flashes.isEmpty()) return
        val now = (client.level?.gameTime ?: return) + partial
        flashes.removeIf { now - it.start > FLASH_TICKS }
        if (flashes.isEmpty()) return
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4 * flashes.size).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for (flash in flashes) {
                val life = ((now - flash.start) / FLASH_TICKS).coerceIn(0f, 1f)
                val size = flash.card.halo * (1.2f + 2.4f * life)
                val strength = (1f - life) * (1f - life) * 1.6f
                val r = ((flash.card.glow shr 16) and 0xFF) / 255f
                val g = ((flash.card.glow shr 8) and 0xFF) / 255f
                val b = (flash.card.glow and 0xFF) / 255f
                val x = (flash.x - camera.x).toFloat()
                val y = (flash.y - camera.y).toFloat()
                val z = (flash.z - camera.z).toFloat()
                VoucherPasses.quad(builder, x, y, z, size, (r * strength + 0.25f * strength).coerceAtMost(1f), (g * strength + 0.25f * strength).coerceAtMost(1f), (b * strength + 0.25f * strength).coerceAtMost(1f), 1f)
            }
            builder.buildOrThrow().use { mesh ->
                RenderSystem.getDevice().createBuffer({ "sniffa voucher flashes" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()).use { vertices ->
                    VoucherPasses.pass(client, VoucherPasses.SPARKLES, vertices, flashes.size * 6)
                }
            }
        }
    }
}

package studio.sniffa.hideandseek.client.voucher

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import studio.sniffa.hideandseek.client.voucher.glow.VoucherFlashes
import studio.sniffa.hideandseek.client.voucher.glow.VoucherGlints
import studio.sniffa.hideandseek.client.voucher.glow.VoucherPasses
import studio.sniffa.hideandseek.client.voucher.glow.VoucherSparkles
import studio.sniffa.hideandseek.client.voucher.glow.VoucherTracker
import studio.sniffa.hideandseek.client.voucher.glow.VoucherTracker.LIFT

object VoucherGlow {

    fun flash(euros: Int, x: Double, y: Double, z: Double) {
        VoucherFlashes.flash(euros, x, y, z)
    }

    fun install() {
        VoucherPasses.register()
        ClientTickEvents.END_CLIENT_TICK.register { client -> VoucherTracker.tick(client) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { VoucherTracker.cards.clear(); VoucherFlashes.clear() } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    private fun draw() {
        val client = Minecraft.getInstance()
        val camera = client.gameRenderer.mainCamera().position()
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        VoucherFlashes.draw(client, camera, partial)
        val cards = VoucherTracker.cards
        if (cards.isEmpty()) return
        val shown = cards.values.filter { !it.first.isRemoved }
        if (shown.isEmpty()) return
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4 * shown.size).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for ((display, card) in shown) {
                val at = display.getPosition(partial)
                val x = (at.x - camera.x).toFloat()
                val y = (at.y + LIFT - camera.y).toFloat()
                val z = (at.z - camera.z).toFloat()
                val r = ((card.glow shr 16) and 0xFF) / 255f
                val g = ((card.glow shr 8) and 0xFF) / 255f
                val b = (card.glow and 0xFF) / 255f
                val phase = ((display.id * 0.6180339f) % 1f)
                for (corner in VoucherPasses.CORNERS) {
                    builder.addVertex(x, y, z).setUv(corner[0] * card.halo, corner[1] * card.halo).setColor(r, g, b, phase)
                }
            }
            builder.buildOrThrow().use { mesh ->
                RenderSystem.getDevice().createBuffer({ "sniffa voucher halos" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()).use { vertices ->
                    VoucherPasses.pass(client, VoucherPasses.HALO, vertices, shown.size * 6)
                }
            }
        }
        VoucherSparkles.draw(client, shown, camera, partial)
        VoucherGlints.draw(client, shown, camera, partial)
    }
}

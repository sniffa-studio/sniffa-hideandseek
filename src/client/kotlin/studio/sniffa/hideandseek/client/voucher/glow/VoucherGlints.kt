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
import org.joml.Matrix4f
import org.joml.Vector3f
import studio.sniffa.hideandseek.client.voucher.VoucherCard

object VoucherGlints {

    private const val GLINT_WITHIN = 24.0
    private const val GLINT_STRENGTH = 0.32f
    private const val FACE_HALF_WIDTH = 0.5f
    private const val FACE_HALF_HEIGHT = 0.3125f
    private const val FACE_DEPTH = 0.0185f

    fun draw(client: Minecraft, shown: List<Pair<Display.ItemDisplay, VoucherCard>>, camera: Vec3, partial: Float) {
        val near = shown.filter { (display, _) ->
            val at = display.getPosition(partial)
            camera.distanceToSqr(at.x, at.y, at.z) <= GLINT_WITHIN * GLINT_WITHIN
        }
        if (near.isEmpty()) return
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 8 * near.size).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            val corner = Vector3f()
            for ((display, _) in near) {
                val state = display.renderState() ?: continue
                val pose = Matrix4f(state.transformation().get(display.calculateInterpolationProgress(partial)).matrix)
                pose.rotateY(Math.PI.toFloat())
                val at = display.getPosition(partial)
                val phase = ((display.id * 0.3819660f) % 1f)
                for (side in floatArrayOf(FACE_DEPTH, -FACE_DEPTH)) {
                    for ((u, v) in arrayOf(0f to 0f, 1f to 0f, 1f to 1f, 0f to 1f)) {
                        val mirrored = if (side > 0) u else 1f - u
                        pose.transformPosition(corner.set((mirrored * 2f - 1f) * FACE_HALF_WIDTH, (1f - v * 2f) * FACE_HALF_HEIGHT, side))
                        builder.addVertex((at.x - camera.x).toFloat() + corner.x, (at.y - camera.y).toFloat() + corner.y, (at.z - camera.z).toFloat() + corner.z)
                            .setUv(u, v).setColor(GLINT_STRENGTH, 0f, 0f, phase)
                    }
                }
            }
            val built = builder.build() ?: return
            built.use { mesh ->
                RenderSystem.getDevice().createBuffer({ "sniffa voucher glints" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()).use { vertices ->
                    VoucherPasses.pass(client, VoucherPasses.GLINT, vertices, near.size * 12)
                }
            }
        }
    }
}

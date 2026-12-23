package studio.sniffa.hideandseek.client.map.paint

import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.resources.model.geometry.BakedQuad
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.state.BlockState

class BlockTones {

    class Faces(val top: IntArray, val front: IntArray) {
        val tone = mean(top.asList())
    }

    private val textures = HashMap<Identifier, IntArray?>()

    fun of(key: String): Faces {
        val id = Identifier.tryParse(key) ?: return plain(UNKNOWN)
        woolOf(id.path)?.let { wool ->
            texture(Identifier.withDefaultNamespace("block/$wool"))?.let { return Faces(it, it) }
        }

        val state = BuiltInRegistries.BLOCK.getValue(id).defaultBlockState()
        return faces(state) ?: plain(state.block.defaultMapColor().col.takeIf { it != 0 }?.let { it or OPAQUE } ?: UNKNOWN)
    }

    private fun faces(state: BlockState): Faces? {
        val model = Minecraft.getInstance().modelManager.blockStateModelSet.get(state)
        val parts = ArrayList<BlockStateModelPart>()
        model.collectParts(RandomSource.create(0L), parts)

        val particle = texture(model.particleMaterial().sprite().contents().name())
        val top = side(state, parts, Direction.UP) ?: particle ?: return null
        return Faces(top, side(state, parts, Direction.SOUTH) ?: top)
    }

    private fun side(state: BlockState, parts: List<BlockStateModelPart>, face: Direction): IntArray? {
        val loose = parts.flatMap { it.getQuads(null) }
        val facing = parts.flatMap { it.getQuads(face) } + loose.filter { it.direction() == face }
        val tones = facing.ifEmpty { loose }.mapNotNull { tone(state, it) }
        return tones.takeIf { it.isNotEmpty() }?.let { all -> IntArray(4) { corner -> mean(all.map { it[corner] }) } }
    }

    private fun tone(state: BlockState, quad: BakedQuad): IntArray? {
        val material = quad.materialInfo()
        val corners = texture(material.sprite().contents().name()) ?: return null
        if (!material.isTinted) return corners
        val source = Minecraft.getInstance().blockColors.getTintSource(state, material.tintIndex()) ?: return corners
        return IntArray(4) { multiplied(corners[it], source.color(state)) }
    }

    private fun texture(sprite: Identifier): IntArray? = textures.getOrPut(sprite) {
        val file = Identifier.fromNamespaceAndPath(sprite.namespace, "textures/${sprite.path}.png")
        val resource = Minecraft.getInstance().resourceManager.getResource(file).orElse(null) ?: return@getOrPut null
        runCatching { resource.open().use { stream -> NativeImage.read(stream).use(::corners) } }.getOrNull()
    }

    private fun corners(image: NativeImage): IntArray? {
        val side = minOf(image.width, image.height)
        val seen = List(4) { ArrayList<Int>() }
        for (y in 0 until side) for (x in 0 until side) {
            val argb = image.getPixel(x, y)
            if (argb ushr 24 >= 128) seen[y * 2 / side * 2 + x * 2 / side] += argb
        }
        val whole = seen.flatten().takeIf { it.isNotEmpty() }?.let(::mean) ?: return null
        return IntArray(4) { corner -> seen[corner].takeIf { it.isNotEmpty() }?.let(::mean) ?: whole }
    }

    private fun plain(argb: Int) = IntArray(4) { argb }.let { Faces(it, it) }

    private fun multiplied(argb: Int, tint: Int): Int {
        fun part(shift: Int) = (argb shr shift and 0xFF) * (tint shr shift and 0xFF) / 255 shl shift
        return OPAQUE or part(16) or part(8) or part(0)
    }

    private fun woolOf(path: String): String? =
        CLOTH.firstOrNull(path::endsWith)?.let { path.removeSuffix(it) + "_wool" }

    companion object {
        private fun mean(tones: List<Int>): Int {
            fun part(shift: Int) = (tones.sumOf { (it shr shift and 0xFF).toLong() } / tones.size).toInt() shl shift
            return OPAQUE or part(16) or part(8) or part(0)
        }

        private const val OPAQUE = 0xFF shl 24
        private const val UNKNOWN = 0xFF7F7F7F.toInt()
        private val CLOTH = listOf("_bed", "_wall_banner", "_banner")
    }
}

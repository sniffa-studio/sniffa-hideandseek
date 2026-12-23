package studio.sniffa.hideandseek.client.map.paint

import studio.sniffa.hideandseek.client.map.MapState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class MapPaint(private val map: MapState.ReadyMap) {

    private val size = map.meta.size
    private val grounds = Array(map.meta.palette.size) { if (it == NOTHING) Ground.VOID else ground(map.meta.palette[it]) }

    private val faces by lazy {
        val tones = BlockTones()
        map.meta.palette.map(tones::of)
    }
    private val blockTones by lazy { IntArray(faces.size) { faces[it].tone } }
    private val plainTops by lazy { IntArray(faces.size) { plain(it, faces[it].tone) } }
    private val fronts by lazy {
        faces.flatMapIndexed { block, face ->
            listOf(blend(face.front[0], face.front[2], 0.5f), blend(face.front[1], face.front[3], 0.5f)).map { plain(block, it) }
        }.toIntArray()
    }
    private val grains by lazy {
        FloatArray(faces.size * 4) { at ->
            val face = faces[at / 4]
            1f + (brightness(face.top[at % 4]) / max(1f, brightness(face.tone)) - 1f).coerceIn(-0.25f, 0.25f) * GRAIN
        }
    }

    fun flat(at: Int): Boolean = groundAt(at).flat

    fun top(block: Int): Int = plainTops[block]

    fun front(block: Int, half: Int): Int = fronts[block * 2 + half]

    fun grain(block: Int, corner: Int): Float = grains[block * 4 + corner]

    private fun plain(block: Int, tone: Int): Int = when (grounds[block]) {
        Ground.SNOW -> SNOW
        Ground.LEAVES -> mapped(tone) { it * LEAF_LIFT }
        Ground.ROCK -> blend(vivid(tone), ROCK, 0.2f)
        Ground.OTHER -> vivid(tone)
        else -> tone
    }

    private fun brightness(argb: Int): Float = ((argb shr 16 and 0xFF) + (argb shr 8 and 0xFF) + (argb and 0xFF)) / 3f

    fun paint(): IntArray {
        val slope = FloatArray(size * size) { lean(it) }
        val near = blurred(slope, 1)
        val wide = blurred(slope, 3)
        val land = FloatArray(size * size) { if (groundAt(it).flat) 0f else 1f }
        val coast = blurred(blurred(land, COAST_REACH), COAST_REACH)

        return IntArray(size * size) { at ->
            val relief = near[at] * 0.6f + wide[at]
            when (groundAt(at)) {
                Ground.SEA -> sea(at, land, coast[at])
                Ground.VOID -> COAST
                Ground.MIRROR -> if (touchesLand(at, land)) MIRROR_RIM else MIRROR
                Ground.LEAVES -> leaves(at, slope[at] * 0.55f + relief * 0.3f)
                Ground.SNOW -> shaded(at, toned(relief * 0.9f, SNOW_DARK, SNOW, SNOW_LIGHT))
                Ground.ICE -> shaded(at, lit(blockTones[blockAt(at)], relief))
                Ground.ROCK -> shaded(at, lit(blend(vivid(blockTones[blockAt(at)]), ROCK, 0.2f), relief))
                Ground.OTHER -> shaded(at, lit(vivid(blockTones[blockAt(at)]), relief))
            }
        }
    }

    private fun groundAt(at: Int): Ground = grounds.getOrElse(blockAt(at)) { Ground.VOID }

    private fun blockAt(at: Int): Int =
        (map.pixels[at * 2].toInt() and 0xFF) or (map.pixels[at * 2 + 1].toInt() and 0xFC shl 6)

    private fun lean(at: Int): Float {
        if (groundAt(at).flat) return 0f
        return when (map.pixels[at * 2 + 1].toInt() and 3) {
            0 -> -1f
            2 -> 1f
            else -> 0f
        }
    }

    private fun leaves(at: Int, light: Float): Int {
        val tone = mapped(blockTones[blockAt(at)]) { it * LEAF_LIFT }
        return toned(light, mapped(tone) { it * 0.6f }, tone, blend(tone, SNOW_LIGHT, 0.35f))
    }

    private fun sea(at: Int, land: FloatArray, coast: Float): Int {
        if (coast > 0f && touchesLand(at, land)) return SHORE
        val shade = (coast * 2.2f).coerceIn(0f, 1f).pow(1.3f) * COAST_SHADE
        return shade.toInt() shl 24 or COAST
    }

    private fun touchesLand(at: Int, land: FloatArray): Boolean {
        val x = at % size
        val z = at / size
        for (dz in max(0, z - 1)..min(size - 1, z + 1)) {
            for (dx in max(0, x - 1)..min(size - 1, x + 1)) {
                if (land[dz * size + dx] > 0f) return true
            }
        }
        return false
    }

    private fun shaded(at: Int, argb: Int): Int {
        if (map.ground != null) return argb
        val x = at % size
        val z = at / size
        val covered = (1..SHADOW_LENGTH).any { step ->
            x >= step && z >= step && groundAt((z - step) * size + x - step) == Ground.LEAVES
        }
        return if (covered) blend(argb, SHADOW, SHADOW_STRENGTH) else argb
    }

    private fun vivid(argb: Int): Int {
        val grey = brightness(argb)
        return mapped(argb) { grey + (it - grey) * VIVID }
    }

    private fun lit(argb: Int, relief: Float): Int {
        val light = 1f + relief.coerceIn(-1f, 1f) * RELIEF_STRENGTH
        return mapped(argb) { it * light }
    }

    private fun toned(light: Float, dark: Int, middle: Int, bright: Int): Int =
        if (light >= 0f) blend(middle, bright, min(1f, light)) else blend(middle, dark, min(1f, -light))

    fun blurred(source: FloatArray, reach: Int): FloatArray =
        blurredAlong(blurredAlong(source, reach, 1, size), reach, size, 1)

    private fun blurredAlong(source: FloatArray, reach: Int, step: Int, line: Int): FloatArray {
        val result = FloatArray(source.size)
        for (row in 0 until size) {
            val start = row * line
            var sum = 0f
            for (offset in -reach..reach) sum += source[start + offset.coerceIn(0, size - 1) * step]
            for (index in 0 until size) {
                result[start + index * step] = sum / (2 * reach + 1)
                sum += source[start + min(size - 1, index + reach + 1) * step]
                sum -= source[start + max(0, index - reach) * step]
            }
        }
        return result
    }

    private enum class Ground(val flat: Boolean = false) { VOID(true), SEA(true), MIRROR(true), SNOW, LEAVES, ICE, ROCK, OTHER }

    companion object {
        private const val NOTHING = 255
        private const val COAST = 0x2C5A92
        private const val COAST_SHADE = 150f
        private const val SHORE = 0xFF4F7FB4.toInt()
        private const val MIRROR = 0x8C52AEEA.toInt()
        private const val MIRROR_RIM = 0xFFE6FBFF.toInt()
        private const val COAST_REACH = 7

        private const val SNOW_DARK = 0xFF9DB2D0.toInt()
        private const val SNOW = 0xFFDCE6F3.toInt()
        private const val SNOW_LIGHT = 0xFFFFFFFF.toInt()
        private const val ROCK = 0xFF707C92.toInt()

        private const val SHADOW = 0xFF324460.toInt()
        private const val SHADOW_STRENGTH = 0.4f
        private const val SHADOW_LENGTH = 2
        private const val RELIEF_STRENGTH = 0.22f
        private const val VIVID = 1.15f
        private const val GRAIN = 0.7f
        private const val LEAF_LIFT = 1.3f

        private val SEAS = setOf("water", "packed_ice", "frosted_ice")
        private val SNOWS = setOf("snow", "snow_block", "powder_snow")
        private const val MIRROR_BLOCK = "waxed_oxidized_copper"
        private val ICES = setOf("ice", "blue_ice")
        private val ROCKS = listOf(
            "tuff", "stone", "andesite", "diorite", "calcite", "gravel", "suspicious_gravel",
            "cobble", "deepslate", "mossy_cobble", "basalt", "blackstone",
        )

        private fun ground(key: String): Ground {
            val name = key.substringAfter(':')
            return when {
                name == MIRROR_BLOCK -> Ground.MIRROR
                name in SEAS -> Ground.SEA
                name in SNOWS -> Ground.SNOW
                name in ICES -> Ground.ICE
                name.endsWith("_leaves") -> Ground.LEAVES
                ROCKS.any { name.startsWith(it) } -> Ground.ROCK
                else -> Ground.OTHER
            }
        }

        private fun blend(from: Int, to: Int, share: Float): Int {
            fun part(shift: Int): Int {
                val start = from shr shift and 0xFF
                return (start + ((to shr shift and 0xFF) - start) * share).toInt() shl shift
            }
            return (0xFF shl 24) or part(16) or part(8) or part(0)
        }

        private inline fun mapped(argb: Int, change: (Float) -> Float): Int {
            val red = change((argb shr 16 and 0xFF).toFloat()).toInt().coerceIn(0, 255)
            val green = change((argb shr 8 and 0xFF).toFloat()).toInt().coerceIn(0, 255)
            val blue = change((argb and 0xFF).toFloat()).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }
    }
}

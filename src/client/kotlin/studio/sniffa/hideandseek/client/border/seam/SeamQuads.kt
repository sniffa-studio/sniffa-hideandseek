package studio.sniffa.hideandseek.client.border.seam

class SeamQuads {
    var floats = FloatArray(4096)
        private set

    var size = 0
        private set

    fun vertex(x: Double, y: Double, z: Double, u: Double, v: Double) {
        if (size + FLOATS_PER_VERTEX > floats.size) floats = floats.copyOf(floats.size * 2)
        floats[size++] = x.toFloat()
        floats[size++] = y.toFloat()
        floats[size++] = z.toFloat()
        floats[size++] = u.toFloat()
        floats[size++] = v.toFloat()
    }

    val count: Int get() = size / FLOATS_PER_VERTEX / 4

    companion object {
        const val FLOATS_PER_VERTEX = 5
    }
}

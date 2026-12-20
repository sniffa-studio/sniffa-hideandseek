package studio.sniffa.hideandseek.client.border.seam

class SeamQuads {
    val floats = ArrayList<Float>()

    fun vertex(x: Double, y: Double, z: Double, u: Double, v: Double) {
        floats += x.toFloat()
        floats += y.toFloat()
        floats += z.toFloat()
        floats += u.toFloat()
        floats += v.toFloat()
    }

    val count: Int get() = floats.size / FLOATS_PER_VERTEX / 4

    companion object {
        const val FLOATS_PER_VERTEX = 5
    }
}

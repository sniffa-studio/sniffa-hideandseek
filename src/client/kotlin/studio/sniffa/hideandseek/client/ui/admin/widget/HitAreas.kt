package studio.sniffa.hideandseek.client.ui.admin.widget

class HitAreas {

    private class Hit(val x0: Int, val y0: Int, val x1: Int, val y1: Int, val run: () -> Unit) {
        fun contains(x: Double, y: Double): Boolean = x >= x0 && x < x1 && y >= y0 && y < y1
    }

    private val hits = ArrayList<Hit>()

    fun clear() {
        hits.clear()
    }

    fun add(x0: Int, y0: Int, x1: Int, y1: Int, run: () -> Unit) {
        hits += Hit(x0, y0, x1, y1, run)
    }

    fun click(x: Double, y: Double): Boolean {
        val hit = hits.lastOrNull { it.contains(x, y) } ?: return false
        hit.run()
        return true
    }
}

package studio.sniffa.hideandseek.client.ui.admin.widget

class Live {

    private val jobs = ArrayList<() -> Unit>()
    private val queued = ArrayList<() -> Unit>()

    fun add(job: () -> Unit) {
        jobs += job
        job()
    }

    fun later(job: () -> Unit) {
        queued += job
    }

    fun clear() {
        jobs.clear()
    }

    fun flush() {
        val now = queued.toList()
        queued.clear()
        now.forEach { it() }
    }

    fun tick() {
        jobs.toList().forEach { it() }
    }
}

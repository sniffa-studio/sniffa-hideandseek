package studio.sniffa.hideandseek.client.cinema.scene.pose

class SceneTrack(private val times: FloatArray, private val values: Array<FloatArray>) {

    fun at(time: Float): FloatArray {
        if (time <= times[0]) {
            return values[0]
        }
        val last = times.size - 1
        if (time >= times[last]) {
            return values[last]
        }
        var high = 1
        while (times[high] < time) {
            high++
        }
        val low = high - 1
        val span = times[high] - times[low]
        val mix = if (span <= 0f) 1f else (time - times[low]) / span
        val from = values[low]
        val to = values[high]
        return FloatArray(3) { from[it] + (to[it] - from[it]) * mix }
    }
}

class SceneClip(val length: Float, val phoneGone: Float, val tracks: Map<String, SceneTrack>)

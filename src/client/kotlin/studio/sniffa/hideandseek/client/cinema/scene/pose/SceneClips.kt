package studio.sniffa.hideandseek.client.cinema.scene.pose

import com.google.gson.JsonParser
import java.io.InputStreamReader

object SceneClips {

    private val clips = HashMap<String, SceneClip?>()

    fun named(name: String): SceneClip? = clips.getOrPut(name) { load(name) }

    private fun load(name: String): SceneClip? {
        if (!name.matches(Regex("[a-z0-9_]+"))) {
            return null
        }
        val stream = SceneClips::class.java.getResourceAsStream("/assets/hideandseek/scenes/$name.json") ?: return null
        val root = stream.use { JsonParser.parseReader(InputStreamReader(it, Charsets.UTF_8)).asJsonObject }
        val tracks = HashMap<String, SceneTrack>()
        for ((bone, channels) in root.getAsJsonObject("bones").entrySet()) {
            for ((channel, keys) in channels.asJsonObject.entrySet()) {
                val list = keys.asJsonArray
                val times = FloatArray(list.size()) { list[it].asJsonArray[0].asFloat }
                val values = Array(list.size()) { index ->
                    val key = list[index].asJsonArray
                    floatArrayOf(key[1].asFloat, key[2].asFloat, key[3].asFloat)
                }
                tracks["$bone.$channel"] = SceneTrack(times, values)
            }
        }
        return SceneClip(root.get("length").asFloat, root.get("phone_gone")?.asFloat ?: Float.MAX_VALUE, tracks)
    }
}

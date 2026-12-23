package studio.sniffa.hideandseek.client.setup.memory

import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.HideAndSeek
import java.io.IOException
import java.nio.file.Files

class GuardMemory(name: String) {

    private val file = FabricLoader.getInstance().configDir.resolve("${HideAndSeek.MOD_ID}-$name.txt")

    fun keep(lines: List<String>) = attempt { Files.write(file, lines) }

    fun forget() = attempt { Files.deleteIfExists(file) }

    fun left(): List<String>? = try {
        if (Files.exists(file)) Files.readAllLines(file) else null
    } catch (failure: IOException) {
        LOGGER.warn("Could not read {}: {}", file, failure.toString())
        null
    }

    private fun attempt(action: () -> Unit) {
        try {
            action()
        } catch (failure: IOException) {
            LOGGER.warn("Could not write {}: {}", file, failure.toString())
        }
    }

    private companion object {
        val LOGGER = LoggerFactory.getLogger("${HideAndSeek.MOD_ID}/guard")
    }
}

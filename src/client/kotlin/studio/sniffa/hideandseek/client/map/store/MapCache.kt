package studio.sniffa.hideandseek.client.map.store

import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.CRC32
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readBytes

object MapCache {

    private val LOGGER = LoggerFactory.getLogger("hideandseek/map")
    private const val KEPT = 3

    class Packed(val pixels: ByteArray, val scene: ByteArray) {
        fun matches(hash: Int): Boolean {
            val sum = CRC32()
            sum.update(pixels)
            sum.update(scene)
            return sum.value.toInt() == hash
        }
    }

    fun read(hash: Int): Packed? = runCatching {
        val file = file(hash).takeIf(Path::exists) ?: return null
        val bytes = ByteBuffer.wrap(file.readBytes())
        val pixels = ByteArray(bytes.getInt()).also(bytes::get)
        val scene = ByteArray(bytes.remaining()).also(bytes::get)
        Packed(pixels, scene).takeIf { it.matches(hash) }
    }.onFailure { LOGGER.warn("Stored map is unreadable, loading it again: {}", it.toString()) }.getOrNull()

    fun write(hash: Int, packed: Packed) {
        if (!packed.matches(hash)) return
        runCatching {
            Files.createDirectories(folder())
            val fresh = Files.createTempFile(folder(), "map", ".part")
            try {
                val head = ByteBuffer.allocate(Int.SIZE_BYTES).putInt(packed.pixels.size).array()
                Files.newOutputStream(fresh).use { out ->
                    out.write(head)
                    out.write(packed.pixels)
                    out.write(packed.scene)
                }
                Files.move(fresh, file(hash), StandardCopyOption.REPLACE_EXISTING)
            } finally {
                fresh.deleteIfExists()
            }
            folder().listDirectoryEntries("*.map").sortedByDescending { it.getLastModifiedTime() }.drop(KEPT)
                .forEach { it.deleteIfExists() }
        }.onFailure { LOGGER.warn("Map could not be stored: {}", it.toString()) }
    }

    private fun folder(): Path = FabricLoader.getInstance().gameDir.resolve("hideandseek").resolve("map")

    private fun file(hash: Int): Path = folder().resolve(Integer.toUnsignedString(hash, 16) + ".map")
}

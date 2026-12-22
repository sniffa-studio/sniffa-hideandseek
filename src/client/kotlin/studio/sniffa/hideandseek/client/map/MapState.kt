package studio.sniffa.hideandseek.client.map

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.util.Util
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.client.map.screen.MapScreen
import studio.sniffa.hideandseek.net.payload.map.MapMetaPayload
import studio.sniffa.hideandseek.net.payload.map.MapNeedPayload
import studio.sniffa.hideandseek.net.payload.map.view.MapViewPayload
import java.io.ByteArrayOutputStream
import java.util.TreeMap
import java.util.zip.DataFormatException
import java.util.zip.Inflater

object MapState {

    private val LOGGER = LoggerFactory.getLogger("hideandseek/map")

    private const val LARGEST_RELIEF = 1600
    private const val PATIENCE_MILLIS = 5_000L

    class ReadyMap(
        val meta: MapMetaPayload,
        val pixels: ByteArray,
        private val scene: ByteArray?,
    ) {
        val ground: MapGround? by lazy {
            scene?.takeIf { meta.size <= LARGEST_RELIEF }?.let { MapGround(meta, it) }
        }
    }

    private val lock = Any()

    private val known = LinkedHashMap<Int, ReadyMap>()

    @Volatile
    private var armedZoneRadius: Int? = null

    @Volatile
    var pickedAt = 0L

    @Volatile
    private var viewing = false

    fun requestView() {
        viewing = true
        ClientPlayNetworking.send(MapViewPayload)
    }

    fun armZone(radius: Int) {
        armedZoneRadius = if (radius > 0) radius else null
    }

    private var assembling: MapMetaPayload? = null
    private var slices: Array<ByteArray?> = emptyArray()
    private var receivedSlices = 0
    private val scene = TreeMap<Int, ByteArray>()
    private var heardAt = 0L

    fun onMeta(meta: MapMetaPayload) {
        val ready = synchronized(lock) {
            known[meta.hash] ?: run {
                val now = System.currentTimeMillis()
                if (assembling?.hash == meta.hash && now - heardAt < PATIENCE_MILLIS) return
                heardAt = now
                assembling = meta
                slices = arrayOfNulls(meta.sliceCount)
                receivedSlices = 0
                scene.clear()
                null
            }
        }

        if (ready != null) {
            open(ready)
        } else {
            ClientPlayNetworking.send(MapNeedPayload(meta.hash))
        }
    }

    fun onSlice(hash: Int, index: Int, bytes: ByteArray) {
        val complete = synchronized(lock) {
            val meta = assembling ?: return
            if (meta.hash == hash && index >= slices.size) {
                scene[index] = bytes
                heardAt = System.currentTimeMillis()
                return
            }
            if (meta.hash != hash || index !in slices.indices || slices[index] != null) return

            slices[index] = bytes
            heardAt = System.currentTimeMillis()
            receivedSlices++
            if (receivedSlices == meta.sliceCount) meta else null
        } ?: return

        val compressed = ByteArray(complete.compressedLength)
        var at = 0
        synchronized(lock) {
            for (slice in slices) {
                slice!!.copyInto(compressed, at)
                at += slice.size
            }
            assembling = null
            slices = emptyArray()
        }

        val blocks = complete.size * complete.size
        val pixels = inflated(compressed, blocks * 2)
        if (pixels == null) {
            LOGGER.warn("Map does not hold {} blocks - dropped.", blocks)
            return
        }

        val ready = ReadyMap(complete, pixels, inflated(joined(scene.values), blocks * MapGround.BYTES_PER_COLUMN))
        scene.clear()
        synchronized(lock) {
            known[complete.hash] = ready
            while (known.size > 2) known.remove(known.keys.first())
        }
        open(ready)
    }

    private fun joined(parts: Collection<ByteArray>): ByteArray =
        ByteArrayOutputStream().also { all -> parts.forEach(all::writeBytes) }.toByteArray()

    private fun inflated(compressed: ByteArray, expected: Int): ByteArray? {
        val inflater = Inflater()
        return try {
            inflater.setInput(compressed)
            ByteArray(expected).takeIf { inflater.inflate(it) == expected }
        } catch (malformed: DataFormatException) {
            null
        } finally {
            inflater.end()
        }
    }

    fun forget() {
        armedZoneRadius = null
        viewing = false
        pickedAt = 0L
        synchronized(lock) {
            assembling = null
            slices = emptyArray()
            receivedSlices = 0
            scene.clear()
        }
    }

    private fun open(ready: ReadyMap) {
        val zoneRadius = armedZoneRadius
        armedZoneRadius = null
        val readOnly = viewing && zoneRadius == null
        viewing = false

        val minecraft = Minecraft.getInstance()
        Util.backgroundExecutor().execute {
            MapTexture.prepare(ready)
            minecraft.execute {
                if (minecraft.level != null) {
                    minecraft.gui.setScreen(MapScreen(ready, zoneRadius, readOnly))
                }
            }
        }
    }
}

package studio.sniffa.hideandseek.client.map

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.util.Util
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.client.map.screen.MapScreen
import studio.sniffa.hideandseek.client.map.store.MapCache
import studio.sniffa.hideandseek.net.payload.map.MapMetaPayload
import studio.sniffa.hideandseek.net.payload.map.MapNeedPayload
import studio.sniffa.hideandseek.net.payload.map.view.MapViewPayload
import java.io.ByteArrayOutputStream
import java.util.TreeMap
import java.util.zip.DataFormatException
import java.util.zip.Inflater
import kotlin.math.max

object MapState {

    private val LOGGER = LoggerFactory.getLogger("hideandseek/map")

    private const val LARGEST_RELIEF = 1600
    private const val PATIENCE_MILLIS = 5_000L
    private const val GIVE_UP_MILLIS = 30_000L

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
    private var loadingSince = 0L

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
            return
        }

        loadingSince = System.currentTimeMillis()
        announce()
        val minecraft = Minecraft.getInstance()
        val connection = minecraft.connection
        Util.backgroundExecutor().execute {
            val stored = MapCache.read(meta.hash)?.let { unpacked(meta, it) }
            minecraft.execute {
                if (minecraft.connection !== connection || assembling !== meta) return@execute
                if (stored != null) {
                    drop()
                    keep(stored)
                } else {
                    ClientPlayNetworking.send(MapNeedPayload(meta.hash))
                }
            }
        }
    }

    fun announce() {
        if (loadingSince == 0L) return
        if (System.currentTimeMillis() - max(loadingSince, heardAt) > GIVE_UP_MILLIS) {
            loadingSince = 0L
            return
        }
        Minecraft.getInstance().player?.sendOverlayMessage(Component.literal("Map lädt …"))
    }

    private fun loaded() {
        if (loadingSince == 0L) return
        loadingSince = 0L
        Minecraft.getInstance().player?.sendOverlayMessage(Component.empty())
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

        val packed = MapCache.Packed(joined(slices.map { it!! }), joined(scene.values))
        drop()

        val ready = unpacked(complete, packed)
        if (ready == null) {
            LOGGER.warn("Map does not hold {} blocks - dropped.", complete.size * complete.size)
            loaded()
            return
        }
        Util.backgroundExecutor().execute { MapCache.write(complete.hash, packed) }
        keep(ready)
    }

    private fun unpacked(meta: MapMetaPayload, packed: MapCache.Packed): ReadyMap? {
        val blocks = meta.size * meta.size
        val pixels = inflated(packed.pixels, blocks * 2) ?: return null
        return ReadyMap(meta, pixels, inflated(packed.scene, blocks * MapGround.BYTES_PER_COLUMN))
    }

    private fun keep(ready: ReadyMap) {
        synchronized(lock) {
            known[ready.meta.hash] = ready
            while (known.size > 2) known.remove(known.keys.first())
        }
        open(ready)
    }

    private fun drop() = synchronized(lock) {
        assembling = null
        slices = emptyArray()
        receivedSlices = 0
        scene.clear()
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
        loadingSince = 0L
        drop()
    }

    private fun open(ready: ReadyMap) {
        val zoneRadius = armedZoneRadius
        armedZoneRadius = null
        val readOnly = viewing && zoneRadius == null
        viewing = false

        if (loadingSince == 0L && !MapTexture.painted(ready)) loadingSince = System.currentTimeMillis()
        announce()
        val minecraft = Minecraft.getInstance()
        Util.backgroundExecutor().execute {
            MapTexture.prepare(ready)
            minecraft.execute {
                loaded()
                if (minecraft.level != null) {
                    minecraft.gui.setScreen(MapScreen(ready, zoneRadius, readOnly))
                }
            }
        }
    }
}

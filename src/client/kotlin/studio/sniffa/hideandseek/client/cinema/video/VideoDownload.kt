package studio.sniffa.hideandseek.client.cinema.video

import com.google.gson.JsonParser
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.net.payload.cinema.VideoPayload
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile

object VideoDownload {

    private const val LONGEST_MINUTES = 10L

    private val LOGGER = LoggerFactory.getLogger("hideandseek-video")

    private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private val loader = Executors.newSingleThreadExecutor { Thread(it, "hideandseek-video-download").apply { isDaemon = true } }

    @Volatile
    var wanted: VideoPayload? = null
        private set

    @Volatile
    var clip: VideoClip? = null
        private set

    @Volatile
    var progress = 0f
        private set

    fun announce(payload: VideoPayload) {
        if (payload.sha256.isEmpty()) return
        if (wanted?.sha256 == payload.sha256) return
        wanted = payload
        if (clip?.sha == payload.sha256) return
        progress = 0f
        loader.execute { fetch(payload) }
    }

    private fun cacheDir(): Path = FabricLoader.getInstance().gameDir.resolve("hideandseek").resolve("video")

    private fun fetch(payload: VideoPayload) {
        try {
            val dir = cacheDir()
            Files.createDirectories(dir)
            val target = dir.resolve(payload.sha256 + ".zip")
            if (!Files.exists(target) || sha256(target) != payload.sha256) {
                val part = dir.resolve(payload.sha256 + ".part")
                val request = HttpRequest.newBuilder(URI.create(payload.url)).timeout(Duration.ofMinutes(5)).GET().build()
                val response = http.send(request, HttpResponse.BodyHandlers.ofInputStream())
                if (response.statusCode() != 200) return
                val total = response.headers().firstValueAsLong("content-length").orElse(payload.sizeKb * 1024L).coerceAtLeast(1L)
                CompletableFuture.delayedExecutor(LONGEST_MINUTES, TimeUnit.MINUTES).execute { runCatching { response.body().close() } }
                response.body().use { input ->
                    Files.newOutputStream(part).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            progress = (done.toFloat() / total).coerceAtMost(0.99f)
                            if (wanted?.sha256 != payload.sha256) return
                        }
                    }
                }
                if (sha256(part) != payload.sha256) {
                    Files.deleteIfExists(part)
                    return
                }
                Files.move(part, target, StandardCopyOption.REPLACE_EXISTING)
            }
            val opened = open(payload.sha256, target)
            if (wanted?.sha256 != payload.sha256) {
                opened.zip.close()
                return
            }
            val old = clip
            clip = opened
            progress = 1f
            old?.zip?.close()
            Files.list(dir).use { files ->
                files.filter { it != target && it.fileName.toString().endsWith(".zip") }.forEach { Files.deleteIfExists(it) }
            }
        } catch (error: Exception) {
            LOGGER.warn("Could not load the intro video", error)
        } finally {
            if (wanted?.sha256 == payload.sha256 && clip?.sha != payload.sha256) wanted = null
        }
    }

    private fun open(sha: String, file: Path): VideoClip {
        val zip = ZipFile(file.toFile())
        val manifest = zip.getInputStream(zip.getEntry("manifest.json")).use { JsonParser.parseString(String(it.readAllBytes())).asJsonObject }
        val audio = zip.getEntry("audio.ogg")?.let { entry -> zip.getInputStream(entry).use { it.readAllBytes() } }
        return VideoClip(
            sha,
            zip,
            manifest.get("fps").asInt,
            manifest.get("frames").asInt,
            manifest.get("width").asInt,
            manifest.get("height").asInt,
            manifest.get("lengthMillis").asInt,
            audio,
        )
    }

    private fun sha256(file: Path): String {
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return HexFormat.of().formatHex(digest.digest())
    }
}

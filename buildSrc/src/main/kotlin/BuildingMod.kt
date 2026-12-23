import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File
import java.net.URI
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class BuildingMod(libs: File, private val version: String, private val folder: String?) {

	private val jar = File(libs, "sniffa-building-$version.jar")
	private val download = File(libs, "download/sniffa-building-$version.jar")

	fun prepare(): Boolean {
		if (!download.isFile && jar.isFile && carriesSharedJars(jar)) {
			download.parentFile.mkdirs()
			jar.renameTo(download)
		}
		if (!download.isFile && !jar.isFile && folder != null) {
			fetch(folder)
		}
		if (download.isFile && (!jar.isFile || carriesSharedJars(jar))) {
			slim(download, jar)
		}
		return jar.isFile
	}

	private fun fetch(folder: String) {
		val name = "sniffa-building-${version.replace('+', '-')}.jar"
		download.parentFile.mkdirs()
		val partial = File(download.path + ".part")
		URI("https://cdn.sniffa.studio/downloads/building/$folder/$name").toURL().openStream().use { input ->
			partial.outputStream().use { input.copyTo(it) }
		}
		partial.renameTo(download)
	}

	private fun slim(source: File, target: File) {
		val partial = File(target.path + ".part")
		ZipFile(source).use { zip ->
			ZipOutputStream(partial.outputStream()).use { out ->
				for (entry in zip.entries()) {
					if (shared(entry.name)) continue
					val bytes = zip.getInputStream(entry).use { it.readBytes() }
					out.putNextEntry(ZipEntry(entry.name))
					out.write(if (entry.name == "fabric.mod.json") withoutSharedJars(bytes) else bytes)
					out.closeEntry()
				}
			}
		}
		partial.renameTo(target)
	}

	private fun carriesSharedJars(jar: File): Boolean =
		ZipFile(jar).use { zip -> zip.entries().asSequence().any { shared(it.name) } }

	private fun withoutSharedJars(manifest: ByteArray): ByteArray {
		@Suppress("UNCHECKED_CAST")
		val json = JsonSlurper().parse(manifest) as MutableMap<String, Any?>
		@Suppress("UNCHECKED_CAST")
		val jars = (json["jars"] as? List<Map<String, Any?>>).orEmpty()
		json["jars"] = jars.filterNot { shared(it["file"].toString()) }
		return JsonOutput.toJson(json).toByteArray()
	}

	private fun shared(path: String): Boolean =
		path.startsWith(BUNDLED) && SHARED_JARS.any { path.removePrefix(BUNDLED).startsWith(it) }

	private companion object {
		const val BUNDLED = "META-INF/jars/"
		val SHARED_JARS = listOf("fabric-api-", "fabric-language-kotlin-", "geckolib-")
	}
}

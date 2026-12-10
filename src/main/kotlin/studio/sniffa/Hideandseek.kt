package studio.sniffa

import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory
import studio.sniffa.net.Payloads
import studio.sniffa.net.payload.session.HandshakePayload
import studio.sniffa.protocol.Protocol
import studio.sniffa.sound.Cues

object Hideandseek : ModInitializer {
	const val MOD_ID: String = "hideandseek"

	private val LOGGER = LoggerFactory.getLogger(MOD_ID)

	val version: String by lazy {
		FabricLoader.getInstance()
			.getModContainer(MOD_ID)
			.map { it.metadata.version.friendlyString }
			.orElse("unknown")
	}

	override fun onInitialize() {
		Payloads.register()

		Cues.install()

		LOGGER.info(
			"Hide & Seek {} loaded, protocol {}, channel {} registered.",
			version, Protocol.VERSION, HandshakePayload.ID,
		)
	}

	fun id(path: String): Identifier
		= Identifier.fromNamespaceAndPath(MOD_ID, path)
}

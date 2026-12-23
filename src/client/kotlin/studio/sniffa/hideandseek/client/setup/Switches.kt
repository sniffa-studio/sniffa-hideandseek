package studio.sniffa.hideandseek.client.setup

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.ability.Ability
import studio.sniffa.hideandseek.net.payload.session.ClientConfigPayload

object Switches {

    const val SWAPPED_KEYS = "tasten"
    const val TIPSY_VIEW = "schwanken"
    const val WINTER_LIGHT = "winterlicht"
    const val ICE_MIRROR = "eisspiegel"
    const val HIDER_MAP = "karte"

    @Volatile
    private var off: Set<String> = emptySet()

    @Volatile
    private var texts: Map<String, ClientConfigPayload.AbilityText> = emptyMap()

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(ClientConfigPayload.TYPE) { payload, _ ->
            off = payload.off.toSet()
            texts = payload.abilities.associateBy { it.id }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                off = emptySet()
                texts = emptyMap()
            }
        }
    }

    fun on(feature: String): Boolean = feature !in off

    fun offered(ability: Ability): Boolean = texts[ability.id]?.enabled != false

    fun name(ability: Ability): String = texts[ability.id]?.name?.ifBlank { null } ?: ability.displayName

    fun description(ability: Ability): String = texts[ability.id]?.description?.ifBlank { null } ?: ability.description
}

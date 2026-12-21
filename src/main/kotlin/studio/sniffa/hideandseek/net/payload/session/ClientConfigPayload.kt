package studio.sniffa.hideandseek.net.payload.session

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class ClientConfigPayload(val off: List<String>, val abilities: List<AbilityText>) : CustomPacketPayload {

    data class AbilityText(val id: String, val name: String, val description: String, val enabled: Boolean)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("client_config")

        val TYPE: CustomPacketPayload.Type<ClientConfigPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, ClientConfigPayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.off.size)
                payload.off.forEach { ByteBufCodecs.STRING_UTF8.encode(buffer, it) }
                ByteBufCodecs.VAR_INT.encode(buffer, payload.abilities.size)
                payload.abilities.forEach {
                    ByteBufCodecs.STRING_UTF8.encode(buffer, it.id)
                    ByteBufCodecs.STRING_UTF8.encode(buffer, it.name)
                    ByteBufCodecs.STRING_UTF8.encode(buffer, it.description)
                    ByteBufCodecs.BOOL.encode(buffer, it.enabled)
                }
            },
            { buffer ->
                val off = List(ByteBufCodecs.VAR_INT.decode(buffer)) { ByteBufCodecs.STRING_UTF8.decode(buffer) }
                val abilities = List(ByteBufCodecs.VAR_INT.decode(buffer)) {
                    AbilityText(
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.BOOL.decode(buffer),
                    )
                }
                ClientConfigPayload(off, abilities)
            },
        )
    }
}

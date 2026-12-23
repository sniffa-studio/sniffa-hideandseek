package studio.sniffa.hideandseek.net.payload.cinema

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class CreditsPayload(val entries: List<Entry>) : CustomPacketPayload {

    data class Entry(val name: String, val roles: List<String>)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("credits")

        val TYPE: CustomPacketPayload.Type<CreditsPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, CreditsPayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.entries.size)
                for (entry in payload.entries) {
                    ByteBufCodecs.STRING_UTF8.encode(buffer, entry.name)
                    ByteBufCodecs.VAR_INT.encode(buffer, entry.roles.size)
                    entry.roles.forEach { ByteBufCodecs.STRING_UTF8.encode(buffer, it) }
                }
            },
            { buffer ->
                val count = ByteBufCodecs.VAR_INT.decode(buffer)
                CreditsPayload(List(count) {
                    val name = ByteBufCodecs.STRING_UTF8.decode(buffer)
                    val roles = List(ByteBufCodecs.VAR_INT.decode(buffer)) { ByteBufCodecs.STRING_UTF8.decode(buffer) }
                    Entry(name, roles)
                })
            },
        )
    }
}

package studio.sniffa.hideandseek.net.payload.shop

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class AbilityLocksPayload(val locks: Map<String, String>) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("ability_locks")

        val TYPE: CustomPacketPayload.Type<AbilityLocksPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, AbilityLocksPayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.locks.size)
                payload.locks.forEach { (id, reason) ->
                    ByteBufCodecs.STRING_UTF8.encode(buffer, id)
                    ByteBufCodecs.STRING_UTF8.encode(buffer, reason)
                }
            },
            { buffer ->
                val count = ByteBufCodecs.VAR_INT.decode(buffer)
                AbilityLocksPayload((0 until count).associate {
                    ByteBufCodecs.STRING_UTF8.decode(buffer) to ByteBufCodecs.STRING_UTF8.decode(buffer)
                })
            },
        )
    }
}

package studio.sniffa.hideandseek.net.payload.seeker

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

@JvmRecord
data class SpottedPayload(val range: Int) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("spotted")

        val TYPE: CustomPacketPayload.Type<SpottedPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, SpottedPayload> = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpottedPayload::range,
            ::SpottedPayload,
        )
    }
}

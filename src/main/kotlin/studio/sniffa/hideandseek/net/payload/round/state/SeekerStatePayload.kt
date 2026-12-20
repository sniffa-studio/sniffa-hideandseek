package studio.sniffa.hideandseek.net.payload.round.state

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

@JvmRecord
data class SeekerStatePayload(val points: Int) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("seeker")

        val TYPE: CustomPacketPayload.Type<SeekerStatePayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, SeekerStatePayload> = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SeekerStatePayload::points,
            ::SeekerStatePayload,
        )
    }
}

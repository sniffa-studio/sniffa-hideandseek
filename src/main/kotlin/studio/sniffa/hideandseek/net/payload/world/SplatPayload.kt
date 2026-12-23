package studio.sniffa.hideandseek.net.payload.world

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

@JvmRecord
data class SplatPayload(val ticks: Int) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("splat")

        val TYPE: CustomPacketPayload.Type<SplatPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, SplatPayload> = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SplatPayload::ticks,
            ::SplatPayload,
        )
    }
}

package studio.sniffa.hideandseek.net.payload.round.player

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class TipsyPayload(val ticks: Int) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("tipsy")

        val TYPE: CustomPacketPayload.Type<TipsyPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, TipsyPayload> = StreamCodec.of(
            { buffer, payload -> ByteBufCodecs.VAR_INT.encode(buffer, payload.ticks) },
            { buffer -> TipsyPayload(ByteBufCodecs.VAR_INT.decode(buffer)) },
        )
    }
}

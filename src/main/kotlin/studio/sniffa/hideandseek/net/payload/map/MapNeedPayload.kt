package studio.sniffa.hideandseek.net.payload.map

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

@JvmRecord
data class MapNeedPayload(val hash: Int) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("map_need")

        val TYPE: CustomPacketPayload.Type<MapNeedPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, MapNeedPayload> = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MapNeedPayload::hash,
            ::MapNeedPayload,
        )
    }
}

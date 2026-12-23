package studio.sniffa.hideandseek.net.payload.map.view

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

object MapViewPayload : CustomPacketPayload {

    val ID: Identifier = HideAndSeek.id("map_view")

    val TYPE: CustomPacketPayload.Type<MapViewPayload> = CustomPacketPayload.Type(ID)

    val CODEC: StreamCodec<in RegistryFriendlyByteBuf, MapViewPayload> = StreamCodec.unit(MapViewPayload)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}

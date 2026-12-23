package studio.sniffa.hideandseek.net.payload.session

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import studio.sniffa.hideandseek.HideAndSeek

data object VersionPayload : CustomPacketPayload {

    val TYPE: CustomPacketPayload.Type<VersionPayload> =
        CustomPacketPayload.Type(HideAndSeek.id("version/" + HideAndSeek.version.substringBefore('+').lowercase()))

    val CODEC: StreamCodec<in RegistryFriendlyByteBuf, VersionPayload> = StreamCodec.unit(this)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}

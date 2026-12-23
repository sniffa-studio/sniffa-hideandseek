package studio.sniffa.hideandseek.net.payload.cinema

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class VideoPayload(
    val kind: Int,
    val url: String,
    val sha256: String,
    val sizeKb: Int,
    val lengthMillis: Int,
    val offsetMillis: Int,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        const val ANNOUNCE = 0
        const val PLAY = 1
        const val STOP = 2

        val ID: Identifier = HideAndSeek.id("video")

        val TYPE: CustomPacketPayload.Type<VideoPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, VideoPayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.kind)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.url)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.sha256)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.sizeKb)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.lengthMillis)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.offsetMillis)
            },
            { buffer ->
                VideoPayload(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                )
            },
        )
    }
}

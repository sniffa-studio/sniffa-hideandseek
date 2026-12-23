package studio.sniffa.hideandseek.net.payload.admin

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class VoiceStatePayload(
    val stage: Boolean,
    val custom: Boolean,
    val speakers: List<String>,
    val muted: List<String>,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("voice")

        val TYPE: CustomPacketPayload.Type<VoiceStatePayload> = CustomPacketPayload.Type(ID)

        private val NAMES = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, VoiceStatePayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.BOOL.encode(buffer, payload.stage)
                ByteBufCodecs.BOOL.encode(buffer, payload.custom)
                NAMES.encode(buffer, payload.speakers)
                NAMES.encode(buffer, payload.muted)
            },
            { buffer ->
                VoiceStatePayload(
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    NAMES.decode(buffer),
                    NAMES.decode(buffer),
                )
            },
        )
    }
}

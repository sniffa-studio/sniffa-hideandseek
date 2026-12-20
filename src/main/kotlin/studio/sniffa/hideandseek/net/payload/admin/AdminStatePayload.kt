package studio.sniffa.hideandseek.net.payload.admin

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class AdminStatePayload(
    val preset: String,
    val presetChanged: Boolean,
    val mode: String,
    val gateOpen: Boolean,
    val admitted: Int,
    val seats: Int,
    val market: Boolean,
    val preview: Boolean,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("admin")

        val TYPE: CustomPacketPayload.Type<AdminStatePayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, AdminStatePayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.preset)
                ByteBufCodecs.BOOL.encode(buffer, payload.presetChanged)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.mode)
                ByteBufCodecs.BOOL.encode(buffer, payload.gateOpen)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.admitted)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.seats)
                ByteBufCodecs.BOOL.encode(buffer, payload.market)
                ByteBufCodecs.BOOL.encode(buffer, payload.preview)
            },
            { buffer ->
                AdminStatePayload(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                )
            },
        )
    }
}

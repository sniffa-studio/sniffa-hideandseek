package studio.sniffa.hideandseek.net.payload.round

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class QuestPayload(
    val active: Boolean,
    val header: String,
    val title: String,
    val label: String,
    val detail: String,
    val hasTarget: Boolean,
    val x: Double,
    val z: Double,
    val points: Int,
    val seconds: Int,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("quest")

        val TYPE: CustomPacketPayload.Type<QuestPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, QuestPayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, if (payload.active) 1 else 0)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.header)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.title)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.label)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.detail)
                ByteBufCodecs.VAR_INT.encode(buffer, if (payload.hasTarget) 1 else 0)
                ByteBufCodecs.DOUBLE.encode(buffer, payload.x)
                ByteBufCodecs.DOUBLE.encode(buffer, payload.z)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.points)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.seconds)
            },
            { buffer ->
                QuestPayload(
                    ByteBufCodecs.VAR_INT.decode(buffer) == 1,
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer) == 1,
                    ByteBufCodecs.DOUBLE.decode(buffer),
                    ByteBufCodecs.DOUBLE.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                )
            },
        )
    }
}

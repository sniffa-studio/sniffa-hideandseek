package studio.sniffa.net.payload.cinema

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.Hideandseek

data class ScenePayload(
    val entityId: Int,
    val scene: String,
    val elapsedTicks: Int,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = Hideandseek.id("scene")

        val TYPE: CustomPacketPayload.Type<ScenePayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, ScenePayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.entityId)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.scene)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.elapsedTicks)
            },
            { buffer ->
                ScenePayload(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                )
            },
        )
    }
}

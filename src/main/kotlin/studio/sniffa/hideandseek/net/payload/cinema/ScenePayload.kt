package studio.sniffa.hideandseek.net.payload.cinema

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.HideAndSeek

data class ScenePayload(
    val entityId: Int,
    val scene: String,
    val elapsedTicks: Int,
    val cameraStart: Vec3?,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("scene")

        val TYPE: CustomPacketPayload.Type<ScenePayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, ScenePayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.entityId)
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.scene)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.elapsedTicks)
                val start = payload.cameraStart
                buffer.writeBoolean(start != null)
                if (start != null) {
                    buffer.writeDouble(start.x)
                    buffer.writeDouble(start.y)
                    buffer.writeDouble(start.z)
                }
            },
            { buffer ->
                ScenePayload(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    if (buffer.readBoolean()) Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()) else null,
                )
            },
        )
    }
}

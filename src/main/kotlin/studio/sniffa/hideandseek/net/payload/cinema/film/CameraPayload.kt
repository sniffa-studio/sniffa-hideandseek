package studio.sniffa.hideandseek.net.payload.cinema.film

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class CameraPayload(val x: Double, val y: Double, val z: Double) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("camera")

        val TYPE: CustomPacketPayload.Type<CameraPayload> = CustomPacketPayload.Type(ID)

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, CameraPayload> = StreamCodec.of(
            { buffer, payload ->
                buffer.writeDouble(payload.x)
                buffer.writeDouble(payload.y)
                buffer.writeDouble(payload.z)
            },
            { buffer -> CameraPayload(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()) },
        )
    }
}

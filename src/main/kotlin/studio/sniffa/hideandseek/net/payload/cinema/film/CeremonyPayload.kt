package studio.sniffa.hideandseek.net.payload.cinema.film

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

data class CeremonyPayload(
    val untilFirstTicks: Int,
    val gapTicks: Int,
    val places: List<Place>,
) : CustomPacketPayload {

    data class Place(
        val x: Double,
        val y: Double,
        val z: Double,
        val yaw: Float,
        val name: String,
        val detail: String,
    )

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val ID: Identifier = HideAndSeek.id("ceremony")

        val TYPE: CustomPacketPayload.Type<CeremonyPayload> = CustomPacketPayload.Type(ID)

        private const val MOST_PLACES = 3

        val CODEC: StreamCodec<in RegistryFriendlyByteBuf, CeremonyPayload> = StreamCodec.of(
            { buffer, payload ->
                ByteBufCodecs.VAR_INT.encode(buffer, payload.untilFirstTicks)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.gapTicks)
                ByteBufCodecs.VAR_INT.encode(buffer, payload.places.size)
                for (place in payload.places) {
                    buffer.writeDouble(place.x)
                    buffer.writeDouble(place.y)
                    buffer.writeDouble(place.z)
                    buffer.writeFloat(place.yaw)
                    ByteBufCodecs.STRING_UTF8.encode(buffer, place.name)
                    ByteBufCodecs.STRING_UTF8.encode(buffer, place.detail)
                }
            },
            { buffer ->
                val untilFirst = ByteBufCodecs.VAR_INT.decode(buffer)
                val gap = ByteBufCodecs.VAR_INT.decode(buffer)
                val count = ByteBufCodecs.VAR_INT.decode(buffer).coerceIn(0, MOST_PLACES)
                val places = List(count) {
                    Place(
                        buffer.readDouble(),
                        buffer.readDouble(),
                        buffer.readDouble(),
                        buffer.readFloat(),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                    )
                }
                CeremonyPayload(untilFirst, gap, places)
            },
        )
    }
}

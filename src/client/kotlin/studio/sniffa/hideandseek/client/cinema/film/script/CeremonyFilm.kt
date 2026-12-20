package studio.sniffa.hideandseek.client.cinema.film.script

import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.PedestalFrames
import studio.sniffa.hideandseek.client.cinema.film.Caption
import studio.sniffa.hideandseek.client.cinema.film.Film
import studio.sniffa.hideandseek.client.cinema.film.Key
import studio.sniffa.hideandseek.client.cinema.film.Shot
import studio.sniffa.hideandseek.client.cinema.stage.Stage
import studio.sniffa.hideandseek.client.ui.text.ShineText
import studio.sniffa.hideandseek.net.payload.cinema.film.CeremonyPayload

object CeremonyFilm {

    private val PLACE_COLOURS = intArrayOf(0xFFF2C65A.toInt(), 0xFFDDE6EF.toInt(), 0xFFD9884A.toInt())
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val TICK_MILLIS = 50L
    private const val LIFT_MILLIS = 1500L
    private const val CEREMONY_BAR_SHARE = 0.13f
    private const val STAGE_WIDE_BACK = 12.0
    private const val STAGE_WIDE_UP = 3.4
    private const val STAGE_WIDE_LOOK_UP = 1.8
    private const val STAGE_MEDIUM_BACK = 6.5
    private const val STAGE_MEDIUM_UP = 2.4
    private const val STAGE_CLOSE_BACK = 3.3
    private const val STAGE_CLOSE_UP = 1.75
    private const val STAGE_LOOK_UP = 1.35
    private const val STAGE_DRUM_MILLIS = 1800L
    private const val STAGE_ARRIVE_EARLY_MILLIS = 150L
    private const val STAGE_PUSH_IN_MILLIS = 900L
    private const val STAGE_WINNER_MILLIS = 4000L

    fun shoot(payload: CeremonyPayload): Film? {
        val places = payload.places
        if (places.isEmpty()) {
            Stage.stop()
            PedestalFrames.stop()
            return null
        }

        val spots = places.map { Vec3(it.x, it.y, it.z) }
        val centre = spots.fold(Vec3.ZERO) { sum, spot -> sum.add(spot) }.scale(1.0 / spots.size)
        val facing = Facing.mean(places.map { it.yaw })
        var spread = 0.0
        for (a in spots) for (b in spots) spread = maxOf(spread, a.distanceTo(b))

        val back = maxOf(STAGE_WIDE_BACK, spread * 1.5 + 4.0)
        val wide = Shot(
            CameraHandoff.take() ?: centre.add(facing.scale(back)).add(0.0, STAGE_WIDE_UP + spread * 0.12, 0.0),
            centre.add(0.0, STAGE_WIDE_LOOK_UP, 0.0),
        )
        fun medium(place: Int): Shot {
            val spot = spots[place]
            val toward = Facing.of(places[place].yaw)
            return Shot(spot.add(toward.scale(STAGE_MEDIUM_BACK)).add(0.0, STAGE_MEDIUM_UP, 0.0), spot.add(0.0, STAGE_LOOK_UP, 0.0))
        }
        fun close(place: Int): Shot {
            val spot = spots[place]
            val toward = Facing.of(places[place].yaw)
            return Shot(spot.add(toward.scale(STAGE_CLOSE_BACK)).add(0.0, STAGE_CLOSE_UP, 0.0), spot.add(0.0, STAGE_LOOK_UP, 0.0))
        }

        val count = places.size
        val first = payload.untilFirstTicks * TICK_MILLIS
        val gap = payload.gapTicks * TICK_MILLIS
        val reveals = LongArray(count) { place -> first + (count - 1 - place) * gap }

        val keys = mutableListOf(Key(0L, null), Key(LIFT_MILLIS, wide))
        val captions = mutableListOf<Caption>()
        var shot = wide
        for (order in 0 until count) {
            val place = count - 1 - order
            val reveal = reveals[place]
            val drum = maxOf(keys.last().at + 1, reveal - STAGE_DRUM_MILLIS)
            keys += Key(drum, shot)
            keys += Key(maxOf(drum + 1, reveal - STAGE_ARRIVE_EARLY_MILLIS), medium(place))
            shot = close(place)
            keys += Key(maxOf(keys.last().at + 1, reveal + STAGE_PUSH_IN_MILLIS), shot)
            captions += Caption(reveal, places[place].name, places[place].detail, WHITE,
                shine = if (place == 0) ShineText.Style.WINNER else null,
                above = "ᴘʟᴀᴛᴢ ${place + 1}", detailColour = PLACE_COLOURS[0])
        }

        keys += Key(reveals[0] + STAGE_WINNER_MILLIS, shot)

        val length = keys.last().at
        val film = Film(System.currentTimeMillis(), keys, captions, "", length, true, CEREMONY_BAR_SHARE, blur = false)
        Stage.begin(spots, places.map { it.yaw }, reveals, length, centre, facing, reveals[0] + STAGE_PUSH_IN_MILLIS)
        PedestalFrames.begin(spots.indices.map { place ->
            PedestalFrames.Frame(spots[place], PedestalFrames.PLACE_TINTS[place.coerceAtMost(PedestalFrames.PLACE_TINTS.size - 1)], reveals[place])
        }, length)
        return film
    }
}

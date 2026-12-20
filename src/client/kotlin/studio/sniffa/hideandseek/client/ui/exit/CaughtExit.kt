package studio.sniffa.hideandseek.client.ui.exit

import net.minecraft.client.gui.screens.DisconnectedScreen
import net.minecraft.client.gui.screens.Screen
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.net.payload.round.player.CaughtPayload

object CaughtExit {

    private const val VALID_MILLIS = 60_000L

    data class Result(val seeker: String, val place: Int, val total: Int, val survivedSeconds: Int?, val points: Int?)

    @Volatile
    private var last: Result? = null

    @Volatile
    private var at = 0L

    fun remember(payload: CaughtPayload) {
        val survived = if (RoundState.clock == RoundState.Clock.HUNT) RoundState.clockSeconds else null
        last = Result(payload.seeker, payload.place, payload.total, survived, RoundState.points)
        at = System.currentTimeMillis()
    }

    @JvmStatic
    fun swap(screen: Screen?): Screen? {
        if (screen !is DisconnectedScreen) return screen
        val result = last ?: return screen
        last = null
        if (System.currentTimeMillis() - at > VALID_MILLIS) return screen
        return CaughtExitScreen(result)
    }
}

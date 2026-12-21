package studio.sniffa.hideandseek.client.cinema

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.film.Film
import studio.sniffa.hideandseek.client.cinema.film.FilmBars
import studio.sniffa.hideandseek.client.cinema.film.FilmCamera
import studio.sniffa.hideandseek.client.cinema.film.script.CameraHandoff
import studio.sniffa.hideandseek.client.cinema.film.script.CeremonyFilm
import studio.sniffa.hideandseek.client.cinema.film.script.RoundFilms
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene
import studio.sniffa.hideandseek.client.cinema.stage.Stage
import studio.sniffa.hideandseek.net.payload.cinema.film.CameraPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.CeremonyPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.IntroPayload
import studio.sniffa.hideandseek.net.payload.round.MomentPayload

object Cinema {

    @Volatile
    private var film: Film? = null

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(CeremonyPayload.TYPE) { payload, _ -> film = CeremonyFilm.shoot(payload) }
        ClientPlayNetworking.registerGlobalReceiver(IntroPayload.TYPE) { payload, _ -> film = RoundFilms.intro(payload) }
        ClientPlayNetworking.registerGlobalReceiver(CameraPayload.TYPE) { payload, _ -> CameraHandoff.offer(payload) }
        ClientPlayNetworking.registerGlobalReceiver(MomentPayload.TYPE) { payload, _ -> moment(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> film = null }
        Stage.install()
        IntroMusic.install()
        PedestalFrames.install()
    }

    @JvmStatic
    fun sceneBars() {
        film = RoundFilms.sceneBars()
    }

    @JvmStatic
    fun sceneReveal(spot: Vec3, yaw: Float, seeker: String, millis: Long) {
        film = RoundFilms.sceneReveal(spot, yaw, seeker, millis)
    }

    private fun moment(payload: MomentPayload) {
        val current = running()
        if (current != null && current.moves) {
            return
        }
        film = RoundFilms.moment(payload)
    }

    private fun running(): Film? {
        val playing = film ?: return null
        if (playing.scene && !SeekerScene.filming()) {
            film = null
            return null
        }
        if (System.currentTimeMillis() - playing.startedAt > playing.length) {
            film = null
            return null
        }
        return playing
    }

    @JvmStatic
    fun showing(): Boolean = running() != null

    @JvmStatic
    fun takesOver(): Boolean = running()?.moves == true || SeekerScene.filming()

    @JvmStatic
    fun blurs(): Boolean = running()?.let { it.moves && it.blur } == true

    private const val REDRAW_AFTER_MILLIS = 2_500L

    private var wasFilming = false
    private var redrawAt = 0L

    private fun redrawAfterScene(filming: Boolean) {
        val now = System.currentTimeMillis()
        if (wasFilming && !filming) {
            redrawAt = now + REDRAW_AFTER_MILLIS
        }
        wasFilming = filming
        if (redrawAt != 0L && now >= redrawAt) {
            redrawAt = 0L
            val client = net.minecraft.client.Minecraft.getInstance()
            val level = client.level ?: return
            runCatching {
                client.levelRenderer.invalidateCompiledGeometry(level, client.options, client.gameRenderer.mainCamera(), client.blockColors)
            }
        }
    }

    @JvmStatic
    fun frame(homeX: Double, homeY: Double, homeZ: Double, homeYaw: Float, homePitch: Float): DoubleArray? {
        val filming = SeekerScene.filming()
        redrawAfterScene(filming)
        if (filming) {
            SeekerScene.camera()?.let { return it }
        }
        val playing = running() ?: return null
        if (!playing.moves) {
            return null
        }
        return FilmCamera.frame(playing, homeX, homeY, homeZ, homeYaw, homePitch)
    }

    @JvmStatic
    fun drawBars(graphics: GuiGraphicsExtractor) {
        val playing = running() ?: return
        FilmBars.draw(graphics, playing)
    }
}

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
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene
import studio.sniffa.hideandseek.client.cinema.stage.Stage
import studio.sniffa.hideandseek.client.cinema.veil.WorldVeil
import studio.sniffa.hideandseek.net.payload.cinema.film.CameraPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.CeremonyPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.IntroPayload
import studio.sniffa.hideandseek.net.payload.round.MomentPayload

object Cinema {

    private const val SCENE_ARRIVES_MILLIS = 5_000L

    @Volatile
    private var film: Film? = null

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(CeremonyPayload.TYPE) { payload, _ -> film = CeremonyFilm.shoot(payload) }
        ClientPlayNetworking.registerGlobalReceiver(IntroPayload.TYPE) { payload, _ -> film = RoundFilms.intro(payload) }
        ClientPlayNetworking.registerGlobalReceiver(CameraPayload.TYPE) { payload, _ -> CameraHandoff.offer(payload) }
        ClientPlayNetworking.registerGlobalReceiver(MomentPayload.TYPE) { payload, _ -> moment(payload) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                film = null
                wasFilming = false
                WorldVeil.forget()
            }
        }
        Stage.install()
        IntroMusic.install()
        PedestalFrames.install()
    }

    @JvmStatic
    fun sceneBars() {
        sceneSeen = false
        film = RoundFilms.sceneBars()
    }

    @JvmStatic
    fun sceneReveal(spot: Vec3, yaw: Float, seeker: String, millis: Long) {
        sceneSeen = false
        film = RoundFilms.sceneReveal(spot, yaw, seeker, millis)
    }

    private fun moment(payload: MomentPayload) {
        val current = running()
        if (current != null && current.moves) {
            return
        }
        film = RoundFilms.moment(payload)
    }

    private var sceneSeen = false

    private fun running(): Film? {
        val playing = film ?: return null
        if (playing.scene) {
            if (SeekerScene.filming()) {
                sceneSeen = true
            } else if (sceneSeen || System.currentTimeMillis() - playing.startedAt > SCENE_ARRIVES_MILLIS) {
                film = null
                return null
            }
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

    private var wasFilming = false
    private var sceneEye: Vec3? = null

    private fun followScene(filming: Boolean, home: Vec3): DoubleArray? {
        val shot = if (filming) SeekerScene.camera() else null
        if (filming && !wasFilming) WorldVeil.arriving()
        if (!filming && wasFilming) WorldVeil.returning(sceneEye)
        wasFilming = filming
        if (shot != null) sceneEye = Vec3(shot[0], shot[1], shot[2])
        WorldVeil.watch(if (filming) sceneEye ?: home else home)
        return shot
    }

    @JvmStatic
    fun frame(homeX: Double, homeY: Double, homeZ: Double, homeYaw: Float, homePitch: Float): DoubleArray? {
        val filming = SeekerScene.filming()
        followScene(filming, Vec3(homeX, homeY, homeZ))?.let { return it }
        val playing = running() ?: return null
        if (!playing.moves) {
            return null
        }
        return FilmCamera.frame(playing, homeX, homeY, homeZ, homeYaw, homePitch)
    }

    @JvmStatic
    fun drawVeil(graphics: GuiGraphicsExtractor) = WorldVeil.draw(graphics, SceneDirector.closing())

    @JvmStatic
    fun drawBars(graphics: GuiGraphicsExtractor) {
        val playing = running() ?: return
        FilmBars.draw(graphics, playing)
    }
}

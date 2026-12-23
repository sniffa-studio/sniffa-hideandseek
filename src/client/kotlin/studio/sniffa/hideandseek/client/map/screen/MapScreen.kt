package studio.sniffa.hideandseek.client.map.screen

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.PlayerFaceExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.util.Util
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.map.MapOverlay
import studio.sniffa.hideandseek.client.map.MapState
import studio.sniffa.hideandseek.client.map.MapTexture
import studio.sniffa.hideandseek.client.map.paint.IceField
import studio.sniffa.hideandseek.client.ui.theme.Palette
import studio.sniffa.hideandseek.net.payload.map.MapTeleportPayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZonePickPayload
import kotlin.math.floor
import kotlin.math.hypot

class MapScreen(
    private val map: MapState.ReadyMap,
    private val zoneRadius: Int? = null,
    private val readOnly: Boolean = false,
) : Screen(Component.literal("Karte")) {

    private val view = MapView(map) { ScreenRectangle(0, 0, width, height) }

    private var pressTravel = 0.0

    private var liftFor: Pair<Double, Double>? = null
    private var lift = 0.0

    private val openedAt = System.currentTimeMillis().let { now ->
        if (now - MapState.pickedAt < REOPEN_MILLIS) now - ARM_MILLIS else now
    }

    private val waitingMillis: Long
        get() = (ARM_MILLIS - (System.currentTimeMillis() - openedAt)).coerceAtLeast(0L)

    private val armed: Boolean get() = waitingMillis == 0L

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        view.glide(Util.getMillis())
        val window = ScreenRectangle(0, 0, width, height)

        IceField.draw(graphics, view, width, height)
        drawTerrain(graphics)
        drawBorder(graphics, window)
        if (!readOnly) {
            drawSelf(graphics)
            drawPick(graphics, mouseX, mouseY, window)
        }
        drawLabels(graphics, mouseX, mouseY)
    }

    override fun init() {
        IceField.load()
    }

    private fun drawTerrain(graphics: GuiGraphicsExtractor) {
        val size = map.meta.size
        val texture = MapTexture.of(map, 1.0 / (view.scale * minecraft.window.guiScale))

        graphics.pose().pushMatrix()
        graphics.pose().translate(
            view.toScreenX(map.meta.originX.toDouble()).toFloat(),
            view.toScreenZ(map.meta.originZ.toDouble()).toFloat(),
        )
        graphics.pose().scale(view.scale.toFloat(), view.scale.toFloat())
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0f, 0f, size, size, size, size, size, size)
        graphics.pose().popMatrix()
    }

    private fun drawPick(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, clip: ScreenRectangle) {
        val worldX = view.toWorldX(mouseX.toDouble())
        val worldZ = shownZ(worldX, mouseY.toDouble())
        if (worldX < map.meta.originX || worldX >= map.meta.originX + map.meta.size ||
            worldZ < map.meta.originZ || worldZ >= map.meta.originZ + map.meta.size
        ) {
            return
        }

        val allowed = BorderZone.current()?.let {
            val margin = if (zoneRadius != null) 0.0 else TELEPORT_MARGIN
            hypot(floor(worldX) + 0.5 - it.centerX, floor(worldZ) + 0.5 - it.centerZ) <= it.radius - margin
        } ?: true

        val onScreen = if (zoneRadius != null) zoneRadius * view.scale else PICK_RADIUS
        val ink = when {
            !armed -> PICK_WAITING
            zoneRadius != null -> if (allowed) ZONE_ALLOWED else PICK_REFUSED
            allowed -> PICK_ALLOWED
            else -> PICK_REFUSED
        }

        MapOverlay.circle(
            graphics,
            MapOverlay.PICK,
            MapOverlay.boxAround(mouseX.toDouble(), mouseY.toDouble(), onScreen * PICK_REACH),
            mouseX.toDouble(),
            mouseY.toDouble(),
            onScreen,
            ink,
            clip,
        )
    }

    private fun drawBorder(graphics: GuiGraphicsExtractor, clip: ScreenRectangle) {
        val ring = BorderZone.current() ?: return

        MapOverlay.circle(
            graphics,
            MapOverlay.BORDER,
            clip,
            view.toScreenX(ring.centerX),
            view.toScreenZ(ring.centerZ - borderLift(ring.centerX, ring.centerZ)),
            ring.radius * view.scale,
            (BorderZone.tint() and 0xFFFFFF) or BORDER_OPACITY,
            clip,
        )
    }

    private fun shownZ(worldX: Double, atZ: Double): Double =
        view.toWorldZ(atZ).let { map.ground?.shownAt(worldX, it) ?: it }

    private fun borderLift(centerX: Double, centerZ: Double): Double {
        val centre = centerX to centerZ
        if (liftFor != centre) {
            liftFor = centre
            lift = map.ground?.levelAround(centerX, centerZ) ?: 0.0
        }
        return lift
    }

    private fun drawSelf(graphics: GuiGraphicsExtractor) {
        val player = minecraft.player ?: return

        graphics.pose().pushMatrix()
        graphics.pose().translate(view.toScreenX(player.x).toFloat(), view.toScreenZ(player.z - (map.ground?.lift(player.x, player.z) ?: 0.0)).toFloat())
        graphics.pose().pushMatrix()
        graphics.pose().rotate(Math.toRadians(player.yRot + 180.0).toFloat())
        for (row in 0 until POINTER) {
            graphics.fill(-row, -FACE / 2 - 1 - POINTER + row, row + 1, -FACE / 2 - POINTER + row, SNOW)
        }
        graphics.pose().popMatrix()
        graphics.fill(-FACE / 2 - 1, -FACE / 2 - 1, FACE / 2 + 1, FACE / 2 + 1, SNOW)
        PlayerFaceExtractor.extractRenderState(graphics, player.skin, -FACE / 2, -FACE / 2, FACE)
        graphics.pose().popMatrix()
    }

    private fun drawLabels(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        val worldX = floor(view.toWorldX(mouseX.toDouble())).toInt()
        val worldZ = floor(shownZ(worldX + 0.5, mouseY.toDouble())).toInt()

        val hint = when {
            readOnly -> "Ziehen verschiebt  ·  Rad zoomt  ·  Esc schließt"
            !armed -> "Bereit in ${(waitingMillis + 999) / 1000} s"
            zoneRadius != null -> "Klicken lässt den Schneesturm los"
            else -> "Klicken teleportiert"
        }
        val row = height - EDGE - font.lineHeight
        graphics.fillGradient(0, height - FADE, width, height, CLEAR, NIGHT)
        graphics.text(font, hint, (width - font.width(hint)) / 2, row, SNOW, true)
        if (!readOnly) graphics.text(font, "$worldX, $worldZ", EDGE, row, Palette.LABEL, true)
    }

    override fun mouseClicked(event: MouseButtonEvent, doubled: Boolean): Boolean {
        if (event.button() == 0) {
            pressTravel = 0.0
            return true
        }
        return super.mouseClicked(event, doubled)
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        if (event.button() != 0) {
            return super.mouseDragged(event, dragX, dragY)
        }

        pressTravel += hypot(dragX, dragY)
        if (pressTravel > CLICK_SLOP) {
            view.pan(dragX, dragY)
        }
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (event.button() == 0 && readOnly) {
            return true
        }
        if (event.button() == 0 && !armed) {
            return true
        }

        if (event.button() == 0 && pressTravel <= CLICK_SLOP) {
            val worldX = floor(view.toWorldX(event.x())).toInt()
            val worldZ = floor(shownZ(worldX + 0.5, event.y())).toInt()

            if (worldX >= map.meta.originX && worldX < map.meta.originX + map.meta.size &&
                worldZ >= map.meta.originZ && worldZ < map.meta.originZ + map.meta.size
            ) {
                if (zoneRadius != null) {
                    ClientPlayNetworking.send(ZonePickPayload(worldX, worldZ))
                } else {
                    ClientPlayNetworking.send(MapTeleportPayload(worldX, worldZ))
                }
                MapState.pickedAt = System.currentTimeMillis()
                onClose()
            }
            return true
        }
        return super.mouseReleased(event)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (scrollY == 0.0) {
            return false
        }

        view.zoomAt(mouseX, mouseY, scrollY)
        return true
    }

    override fun isPauseScreen(): Boolean = false

    companion object {
        private const val SNOW = 0xFFF2F6FF.toInt()
        private const val EDGE = 8
        private const val FADE = 40
        private const val CLEAR = 0x00070D18
        private const val NIGHT = 0xD8070D18.toInt()
        private const val FACE = 8
        private const val POINTER = 4

        private const val CLICK_SLOP = 4.0

        private const val PICK_RADIUS = 9.0

        private const val PICK_REACH = 2.0

        private const val ARM_MILLIS = 3_000L

        private const val REOPEN_MILLIS = 5_000L

        private const val TELEPORT_MARGIN = 2.0

        private const val PICK_ALLOWED = 0xD84EC471.toInt()
        private const val PICK_REFUSED = 0xD8FC301E.toInt()
        private const val PICK_WAITING = 0xC08A7A66.toInt()
        private const val ZONE_ALLOWED = 0xB39FD4FF.toInt()

        private const val BORDER_OPACITY = 0xE6000000.toInt()
    }
}

package studio.sniffa.hideandseek.client.map.screen

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.map.MapOverlay
import studio.sniffa.hideandseek.client.map.MapState
import studio.sniffa.hideandseek.client.map.MapTexture
import studio.sniffa.hideandseek.client.map.screen.MapView.Companion.INSET
import studio.sniffa.hideandseek.client.ui.title.WinterScene
import studio.sniffa.hideandseek.net.payload.map.MapTeleportPayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZonePickPayload
import kotlin.math.floor
import kotlin.math.hypot

class MapScreen(
    private val map: MapState.ReadyMap,
    private val zoneRadius: Int? = null,
    private val readOnly: Boolean = false,
) : Screen(Component.literal("Karte")) {

    private val view = MapView(map, { width }, { height })

    private var pressTravel = 0.0

    private val openedAt = System.currentTimeMillis().let { now ->
        if (now - MapState.pickedAt < REOPEN_MILLIS) now - ARM_MILLIS else now
    }

    private val waitingMillis: Long
        get() = (ARM_MILLIS - (System.currentTimeMillis() - openedAt)).coerceAtLeast(0L)

    private val armed: Boolean get() = waitingMillis == 0L

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val sheet = ScreenRectangle(0, 0, width, height)
        val inside = ScreenRectangle(INSET, INSET, width - 2 * INSET, height - 2 * INSET)

        MapOverlay.panel(graphics, MapOverlay.SHEET, sheet, OPAQUE)
        WinterScene.drift(graphics, width, height)

        graphics.enableScissor(inside.left(), inside.top(), inside.right(), inside.bottom())
        drawTerrain(graphics)
        drawBorder(graphics, inside)
        if (!readOnly) {
            drawSelf(graphics)
            drawPick(graphics, mouseX, mouseY, inside)
        }
        graphics.disableScissor()

        WinterScene.lights(graphics, width)
        MapCompass.draw(graphics, font, sheet)
        drawReadout(graphics, mouseX, mouseY, sheet)
    }

    private fun drawTerrain(graphics: GuiGraphicsExtractor) {
        val texture = MapTexture.of(map)
        val size = map.meta.size

        graphics.blit(
            RenderPipelines.GUI_TEXTURED, texture,
            view.toScreenX(map.meta.originX.toDouble()).toInt(),
            view.toScreenZ(map.meta.originZ.toDouble()).toInt(),
            0f, 0f,
            (size * view.scale).toInt(), (size * view.scale).toInt(),
            size, size,
            size, size,
        )
    }

    private fun drawPick(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, clip: ScreenRectangle) {
        val worldX = view.toWorldX(mouseX.toDouble())
        val worldZ = view.toWorldZ(mouseY.toDouble())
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
            MapOverlay.wholeScreen(width, height),
            view.toScreenX(ring.centerX),
            view.toScreenZ(ring.centerZ),
            ring.radius * view.scale,
            (BorderZone.tint() and 0xFFFFFF) or BORDER_OPACITY,
            clip,
        )
    }

    private fun drawSelf(graphics: GuiGraphicsExtractor) {
        val player = minecraft.player ?: return
        val x = view.toScreenX(player.x).toInt()
        val z = view.toScreenZ(player.z).toInt()

        graphics.fill(x - 3, z - 3, x + 3, z + 3, SNOW)
        graphics.fill(x - 2, z - 2, x + 2, z + 2, SELF)
    }

    private fun drawReadout(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, sheet: ScreenRectangle) {
        val worldX = floor(view.toWorldX(mouseX.toDouble())).toInt()
        val worldZ = floor(view.toWorldZ(mouseY.toDouble())).toInt()

        val line = if (readOnly) {
            "Ziehen verschiebt  ·  Rad zoomt  ·  Esc schließt"
        } else if (armed) {
            if (zoneRadius != null) {
                "$worldX, $worldZ  ·  Klicken lässt den Schneesturm los  ·  Esc bricht ab"
            } else {
                "$worldX, $worldZ  ·  Klicken teleportiert  ·  Rad zoomt  ·  Esc schließt"
            }
        } else {
            "$worldX, $worldZ  ·  Gerät fährt hoch  ·  noch ${(waitingMillis + 999) / 1000} s"
        }
        graphics.text(
            font, line,
            (width - font.width(line)) / 2,
            sheet.bottom() - INSET - font.lineHeight,
            SNOW, true,
        )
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
            val worldZ = floor(view.toWorldZ(event.y())).toInt()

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
        private const val SELF = 0xFFD62A47.toInt()

        private const val OPAQUE = 0xFFFFFFFF.toInt()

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

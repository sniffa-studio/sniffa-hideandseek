package studio.sniffa.client.net

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.client.state.AbilityCooldowns
import studio.sniffa.client.state.RoundState
import studio.sniffa.client.map.MapState
import studio.sniffa.client.map.MapTexture
import studio.sniffa.client.crew.CrewView
import studio.sniffa.client.seeker.radar.GlowSight
import studio.sniffa.client.seeker.track.HeatMap
import studio.sniffa.client.seeker.track.CompassRose
import studio.sniffa.client.seeker.track.HotCold
import studio.sniffa.client.seeker.radar.ScanPulse
import studio.sniffa.client.prop.Props
import studio.sniffa.client.seeker.radar.ScanTags
import studio.sniffa.client.ui.hud.ScanReadout
import studio.sniffa.client.ui.hud.SpottedWarning
import studio.sniffa.net.payload.ClockPayload
import studio.sniffa.net.payload.CooldownPayload
import studio.sniffa.net.payload.PricesPayload
import studio.sniffa.client.state.ServerPrices
import studio.sniffa.net.payload.CrewPayload
import studio.sniffa.net.payload.GlowPayload
import studio.sniffa.net.payload.MapMetaPayload
import studio.sniffa.net.payload.MapSlicePayload
import studio.sniffa.net.payload.HeatPayload
import studio.sniffa.net.payload.BearingPayload
import studio.sniffa.net.payload.TracksPayload
import studio.sniffa.client.seeker.track.Footprints
import studio.sniffa.net.payload.HotColdPayload
import studio.sniffa.net.payload.PropPayload
import studio.sniffa.net.payload.DisguisePayload
import studio.sniffa.net.payload.SplatPayload
import studio.sniffa.net.payload.CloudPayload
import studio.sniffa.client.winter.weather.SnowClouds
import studio.sniffa.client.winter.weather.SnowSplat
import studio.sniffa.net.payload.RadarPayload
import studio.sniffa.net.payload.RolePayload
import studio.sniffa.net.payload.RoundStatePayload
import studio.sniffa.net.payload.SpottedPayload
import studio.sniffa.net.payload.VoucherPayload
import studio.sniffa.client.voucher.VoucherPop
import studio.sniffa.client.voucher.VoucherGlow
import studio.sniffa.net.payload.ScanTagPayload
import studio.sniffa.net.payload.ScanWavePayload
import studio.sniffa.net.payload.SeekerStatePayload
import studio.sniffa.net.payload.ZoneArmPayload
import studio.sniffa.net.payload.ZonePayload
import studio.sniffa.client.border.zone.DangerZone
import studio.sniffa.client.light.beam.SkyBeams
import studio.sniffa.client.light.lamp.Lanterns
import studio.sniffa.net.payload.LanternPayload
import studio.sniffa.net.payload.BeamPayload

object RoundSync {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(RoundStatePayload.TYPE) { payload, _ ->
            val before = RoundState.phase
            RoundState.accept(payload.phase, payload.elapsedSeconds, payload.remainingHiders)
            if (RoundState.phase != before && RoundState.phase == RoundState.Phase.HIDING) {
                AbilityCooldowns.forget()
                ScanTags.forget()
            }
        }

        ClientPlayNetworking.registerGlobalReceiver(ClockPayload.TYPE) { payload, _ ->
            RoundState.acceptClock(payload.state, payload.seconds, payload.progress, payload.hidersAtStart, payload.seekers)
        }

        ClientPlayNetworking.registerGlobalReceiver(SeekerStatePayload.TYPE) { payload, _ ->
            RoundState.acceptPoints(payload.points)
        }

        ClientPlayNetworking.registerGlobalReceiver(RadarPayload.TYPE) { payload, _ ->
            ScanReadout.show(payload.count, payload.range)
        }

        ClientPlayNetworking.registerGlobalReceiver(SpottedPayload.TYPE) { payload, _ ->
            SpottedWarning.show(payload.range)
        }

        ClientPlayNetworking.registerGlobalReceiver(VoucherPayload.TYPE) { payload, _ ->
            if (payload.finder >= 1) VoucherPop.show(payload.euros, payload.finder == 2) else VoucherGlow.flash(payload.euros, payload.x, payload.y, payload.z)
        }

        ClientPlayNetworking.registerGlobalReceiver(RolePayload.TYPE) { payload, _ ->
            RoundState.acceptRole(payload.ordinal)
        }

        ClientPlayNetworking.registerGlobalReceiver(ScanWavePayload.TYPE) { payload, _ ->
            ScanPulse.cast(payload.x, payload.y, payload.z, payload.range)
        }

        ClientPlayNetworking.registerGlobalReceiver(HeatPayload.TYPE) { payload, _ ->
            HeatMap.show(payload.x, payload.y, payload.z, payload.radius)
        }

        ClientPlayNetworking.registerGlobalReceiver(HotColdPayload.TYPE) { payload, _ ->
            HotCold.accept(payload.reading, payload.live)
        }

        ClientPlayNetworking.registerGlobalReceiver(TracksPayload.TYPE) { payload, _ ->
            Footprints.accept(payload.prints)
        }

        ClientPlayNetworking.registerGlobalReceiver(BearingPayload.TYPE) { payload, _ ->
            CompassRose.accept(payload.degrees, payload.live)
        }

        ClientPlayNetworking.registerGlobalReceiver(CooldownPayload.TYPE) { payload, _ ->
            AbilityCooldowns.accept(payload.secondsLeft)
        }

        ClientPlayNetworking.registerGlobalReceiver(PricesPayload.TYPE) { payload, _ ->
            ServerPrices.accept(payload.prices)
        }

        ClientPlayNetworking.registerGlobalReceiver(PropPayload.TYPE) { payload, _ ->
            Props.accept(payload.kind, payload.x, payload.y, payload.z, payload.yaw, payload.seconds)
        }

        ClientPlayNetworking.registerGlobalReceiver(DisguisePayload.TYPE) { payload, _ ->
            Props.wear(payload.entityId, payload.kind, payload.seconds)
        }

        ClientPlayNetworking.registerGlobalReceiver(SplatPayload.TYPE) { payload, _ ->
            SnowSplat.hit(payload.ticks)
        }

        ClientPlayNetworking.registerGlobalReceiver(CloudPayload.TYPE) { payload, _ ->
            SnowClouds.accept(payload.x, payload.y, payload.z, payload.radius, payload.seconds)
        }

        ClientPlayNetworking.registerGlobalReceiver(GlowPayload.TYPE) { payload, _ ->
            GlowSight.accept(payload.entityIds, payload.seconds)
        }

        ClientPlayNetworking.registerGlobalReceiver(CrewPayload.TYPE) { payload, _ ->
            CrewView.accept(payload.hiders, payload.seekers)
        }

        ClientPlayNetworking.registerGlobalReceiver(MapMetaPayload.TYPE) { payload, _ ->
            MapState.onMeta(payload)
        }
        ClientPlayNetworking.registerGlobalReceiver(MapSlicePayload.TYPE) { payload, _ ->
            MapState.onSlice(payload.hash, payload.index, payload.bytes)
        }

        ClientPlayNetworking.registerGlobalReceiver(ScanTagPayload.TYPE) { payload, _ ->
            ScanTags.accept(payload.entityIds)
        }

        ClientPlayNetworking.registerGlobalReceiver(ZoneArmPayload.TYPE) { payload, _ ->
            MapState.armZone(payload.radius)
        }

        ClientPlayNetworking.registerGlobalReceiver(ZonePayload.TYPE) { payload, _ ->
            DangerZone.accept(payload.x, payload.z, payload.radius, payload.secondsLeft)
        }

        ClientPlayNetworking.registerGlobalReceiver(BeamPayload.TYPE) { payload, _ ->
            SkyBeams.accept(payload.id, payload.x, payload.y, payload.z, payload.argb, payload.on != 0)
        }

        ClientPlayNetworking.registerGlobalReceiver(LanternPayload.TYPE) { payload, _ ->
            Lanterns.accept(payload.uuid, payload.millis)
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            RoundState.forget()
            ScanPulse.forget()
            HeatMap.forget()
            GlowSight.forget()
            CrewView.forget()
            MapState.forget()
            DangerZone.forget()
            HotCold.forget()
            CompassRose.forget()
            ScanTags.forget()
            Props.forget()
            SnowSplat.forget()
            SnowClouds.forget()
            AbilityCooldowns.forget()
            ServerPrices.forget()
            Footprints.forget()
            MapTexture.forget()
            ScanReadout.forget()
            SpottedWarning.forget()
        }
    }
}

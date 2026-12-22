package studio.sniffa.hideandseek.client.net.round

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.client.seeker.radar.GlowSight
import studio.sniffa.hideandseek.client.seeker.radar.ScanPulse
import studio.sniffa.hideandseek.client.seeker.radar.ScanTags
import studio.sniffa.hideandseek.client.seeker.track.CompassRose
import studio.sniffa.hideandseek.client.seeker.track.Footprints
import studio.sniffa.hideandseek.client.seeker.track.HeatMap
import studio.sniffa.hideandseek.client.seeker.track.HotCold
import studio.sniffa.hideandseek.client.ui.hud.notice.ScanReadout
import studio.sniffa.hideandseek.client.ui.hud.notice.SpottedWarning
import studio.sniffa.hideandseek.net.payload.seeker.SpottedPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.GlowPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.RadarPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.ScanTagPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.ScanWavePayload
import studio.sniffa.hideandseek.net.payload.seeker.track.BearingPayload
import studio.sniffa.hideandseek.net.payload.seeker.track.HeatPayload
import studio.sniffa.hideandseek.net.payload.seeker.track.HotColdPayload
import studio.sniffa.hideandseek.net.payload.seeker.track.TracksPayload

object SeekerSync {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(RadarPayload.TYPE) { payload, _ ->
            ScanReadout.show(payload.count, payload.range)
        }

        ClientPlayNetworking.registerGlobalReceiver(SpottedPayload.TYPE) { payload, _ ->
            SpottedWarning.show(payload.range)
        }

        ClientPlayNetworking.registerGlobalReceiver(ScanWavePayload.TYPE) { payload, _ ->
            ScanPulse.cast(payload.x, payload.y, payload.z, payload.range)
        }

        ClientPlayNetworking.registerGlobalReceiver(ScanTagPayload.TYPE) { payload, _ ->
            ScanTags.accept(payload.entityIds)
        }

        ClientPlayNetworking.registerGlobalReceiver(GlowPayload.TYPE) { payload, _ ->
            GlowSight.accept(payload.entityIds, payload.seconds)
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

        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                ScanPulse.forget()
                HeatMap.forget()
                GlowSight.forget()
                HotCold.forget()
                CompassRose.forget()
                ScanTags.forget()
                Footprints.forget()
                ScanReadout.forget()
                SpottedWarning.forget()
            }
        }
    }
}

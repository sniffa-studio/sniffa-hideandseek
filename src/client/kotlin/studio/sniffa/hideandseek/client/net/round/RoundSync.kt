package studio.sniffa.hideandseek.client.net.round

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.client.border.zone.DangerZone
import studio.sniffa.hideandseek.client.crew.CrewView
import studio.sniffa.hideandseek.client.map.MapState
import studio.sniffa.hideandseek.client.seeker.radar.ScanTags
import studio.sniffa.hideandseek.client.state.AbilityCooldowns
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.net.payload.round.player.CrewPayload
import studio.sniffa.hideandseek.net.payload.round.state.ClockPayload
import studio.sniffa.hideandseek.net.payload.round.state.RolePayload
import studio.sniffa.hideandseek.net.payload.round.state.RoundStatePayload
import studio.sniffa.hideandseek.net.payload.round.state.SeekerStatePayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZoneArmPayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZonePayload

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

        ClientPlayNetworking.registerGlobalReceiver(RolePayload.TYPE) { payload, _ ->
            RoundState.acceptRole(payload.ordinal)
        }

        ClientPlayNetworking.registerGlobalReceiver(CrewPayload.TYPE) { payload, _ ->
            CrewView.accept(payload.hiders, payload.seekers)
        }

        ClientPlayNetworking.registerGlobalReceiver(ZoneArmPayload.TYPE) { payload, _ ->
            MapState.armZone(payload.radius)
        }

        ClientPlayNetworking.registerGlobalReceiver(ZonePayload.TYPE) { payload, _ ->
            DangerZone.accept(payload.x, payload.z, payload.radius, payload.secondsLeft)
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                RoundState.forget()
                CrewView.forget()
                DangerZone.forget()
            }
        }
    }
}

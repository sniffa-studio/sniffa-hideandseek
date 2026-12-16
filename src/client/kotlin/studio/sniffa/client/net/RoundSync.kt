package studio.sniffa.client.net

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.client.border.zone.DangerZone
import studio.sniffa.client.crew.CrewView
import studio.sniffa.client.map.MapState
import studio.sniffa.client.seeker.radar.ScanTags
import studio.sniffa.client.state.AbilityCooldowns
import studio.sniffa.client.state.RoundState
import studio.sniffa.net.payload.round.ClockPayload
import studio.sniffa.net.payload.round.CrewPayload
import studio.sniffa.net.payload.round.RolePayload
import studio.sniffa.net.payload.round.RoundStatePayload
import studio.sniffa.net.payload.round.SeekerStatePayload
import studio.sniffa.net.payload.round.ZoneArmPayload
import studio.sniffa.net.payload.round.ZonePayload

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

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            RoundState.forget()
            CrewView.forget()
            DangerZone.forget()
        }
    }
}

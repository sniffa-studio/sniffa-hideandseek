package studio.sniffa.hideandseek.client.net.round

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.net.payload.round.zone.BorderPayload

object BorderSync {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(BorderPayload.TYPE) { payload, _ ->
            BorderZone.accept(
                payload.centerX,
                payload.centerZ,
                payload.radius,
                payload.targetRadius,
                payload.durationMillis,
            )
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { BorderZone.forget() } }
    }
}

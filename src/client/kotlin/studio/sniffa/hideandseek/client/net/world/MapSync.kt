package studio.sniffa.hideandseek.client.net.world

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.client.map.MapState
import studio.sniffa.hideandseek.client.map.MapTexture
import studio.sniffa.hideandseek.net.payload.map.MapMetaPayload
import studio.sniffa.hideandseek.net.payload.map.MapSlicePayload

object MapSync {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(MapMetaPayload.TYPE) { payload, _ ->
            MapState.onMeta(payload)
        }

        ClientPlayNetworking.registerGlobalReceiver(MapSlicePayload.TYPE) { payload, _ ->
            MapState.onSlice(payload.hash, payload.index, payload.bytes)
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                MapState.forget()
                MapTexture.forget()
            }
        }
    }
}

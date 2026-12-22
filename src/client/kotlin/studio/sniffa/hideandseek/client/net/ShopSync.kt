package studio.sniffa.hideandseek.client.net

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.client.state.AbilityCooldowns
import studio.sniffa.hideandseek.client.state.ServerPrices
import studio.sniffa.hideandseek.net.payload.shop.CooldownPayload
import studio.sniffa.hideandseek.net.payload.shop.AbilityLocksPayload
import studio.sniffa.hideandseek.net.payload.shop.PricesPayload

object ShopSync {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(CooldownPayload.TYPE) { payload, _ ->
            AbilityCooldowns.accept(payload.secondsLeft)
        }

        ClientPlayNetworking.registerGlobalReceiver(PricesPayload.TYPE) { payload, _ ->
            ServerPrices.accept(payload.prices)
        }

        ClientPlayNetworking.registerGlobalReceiver(AbilityLocksPayload.TYPE) { payload, _ ->
            ServerPrices.acceptLocks(payload.locks)
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                AbilityCooldowns.forget()
                ServerPrices.forget()
            }
        }
    }
}

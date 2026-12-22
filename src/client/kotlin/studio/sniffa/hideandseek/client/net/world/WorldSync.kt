package studio.sniffa.hideandseek.client.net.world

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.client.light.beam.SkyBeams
import studio.sniffa.hideandseek.client.light.lamp.Lanterns
import studio.sniffa.hideandseek.client.prop.Props
import studio.sniffa.hideandseek.client.voucher.VoucherGlow
import studio.sniffa.hideandseek.client.voucher.VoucherPop
import studio.sniffa.hideandseek.client.winter.weather.SnowClouds
import studio.sniffa.hideandseek.client.winter.weather.SnowSplat
import studio.sniffa.hideandseek.net.payload.world.CloudPayload
import studio.sniffa.hideandseek.net.payload.world.SplatPayload
import studio.sniffa.hideandseek.net.payload.world.VoucherPayload
import studio.sniffa.hideandseek.net.payload.world.light.BeamPayload
import studio.sniffa.hideandseek.net.payload.world.light.LanternPayload
import studio.sniffa.hideandseek.net.payload.world.prop.DisguisePayload
import studio.sniffa.hideandseek.net.payload.world.prop.PropPayload

object WorldSync {

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(VoucherPayload.TYPE) { payload, _ ->
            if (payload.finder >= 1) VoucherPop.show(payload.euros, payload.finder == 2) else VoucherGlow.flash(payload.euros, payload.x, payload.y, payload.z)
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

        ClientPlayNetworking.registerGlobalReceiver(BeamPayload.TYPE) { payload, _ ->
            SkyBeams.accept(payload.id, payload.x, payload.y, payload.z, payload.argb, payload.on != 0)
        }

        ClientPlayNetworking.registerGlobalReceiver(LanternPayload.TYPE) { payload, _ ->
            Lanterns.accept(payload.uuid, payload.millis)
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                Props.forget()
                SnowSplat.forget()
                SnowClouds.forget()
            }
        }
    }
}

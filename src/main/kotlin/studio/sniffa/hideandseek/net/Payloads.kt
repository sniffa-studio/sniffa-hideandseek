package studio.sniffa.hideandseek.net

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import studio.sniffa.hideandseek.net.payload.admin.AdminStatePayload
import studio.sniffa.hideandseek.net.payload.admin.VoiceStatePayload
import studio.sniffa.hideandseek.net.payload.session.ClientConfigPayload
import studio.sniffa.hideandseek.net.payload.shop.AbilityLocksPayload
import studio.sniffa.hideandseek.net.payload.cinema.CreditsPayload
import studio.sniffa.hideandseek.net.payload.cinema.ScenePayload
import studio.sniffa.hideandseek.net.payload.cinema.VideoPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.CameraPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.CeremonyPayload
import studio.sniffa.hideandseek.net.payload.cinema.film.IntroPayload
import studio.sniffa.hideandseek.net.payload.map.MapMetaPayload
import studio.sniffa.hideandseek.net.payload.map.MapNeedPayload
import studio.sniffa.hideandseek.net.payload.map.view.MapViewPayload
import studio.sniffa.hideandseek.net.payload.map.MapSlicePayload
import studio.sniffa.hideandseek.net.payload.map.MapTeleportPayload
import studio.sniffa.hideandseek.net.payload.round.MomentPayload
import studio.sniffa.hideandseek.net.payload.round.QuestPayload
import studio.sniffa.hideandseek.net.payload.round.player.CaughtPayload
import studio.sniffa.hideandseek.net.payload.round.player.CrewPayload
import studio.sniffa.hideandseek.net.payload.round.player.TipsyPayload
import studio.sniffa.hideandseek.net.payload.round.state.ClockPayload
import studio.sniffa.hideandseek.net.payload.round.state.RolePayload
import studio.sniffa.hideandseek.net.payload.round.state.RoundStatePayload
import studio.sniffa.hideandseek.net.payload.round.state.SeekerStatePayload
import studio.sniffa.hideandseek.net.payload.round.zone.BorderPayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZoneArmPayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZonePayload
import studio.sniffa.hideandseek.net.payload.round.zone.ZonePickPayload
import studio.sniffa.hideandseek.net.payload.seeker.SpottedPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.GlowPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.RadarPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.ScanTagPayload
import studio.sniffa.hideandseek.net.payload.seeker.radar.ScanWavePayload
import studio.sniffa.hideandseek.net.payload.seeker.track.BearingPayload
import studio.sniffa.hideandseek.net.payload.seeker.track.HeatPayload
import studio.sniffa.hideandseek.net.payload.seeker.track.HotColdPayload
import studio.sniffa.hideandseek.net.payload.seeker.track.TracksPayload
import studio.sniffa.hideandseek.net.payload.session.HandshakePayload
import studio.sniffa.hideandseek.net.payload.session.ModsPayload
import studio.sniffa.hideandseek.net.payload.session.VersionPayload
import studio.sniffa.hideandseek.net.payload.shop.CooldownPayload
import studio.sniffa.hideandseek.net.payload.shop.PricesPayload
import studio.sniffa.hideandseek.net.payload.shop.PurchaseRequestPayload
import studio.sniffa.hideandseek.net.payload.world.CloudPayload
import studio.sniffa.hideandseek.net.payload.world.SplatPayload
import studio.sniffa.hideandseek.net.payload.world.VoucherPayload
import studio.sniffa.hideandseek.net.payload.world.light.BeamPayload
import studio.sniffa.hideandseek.net.payload.world.light.LanternPayload
import studio.sniffa.hideandseek.net.payload.world.prop.DisguisePayload
import studio.sniffa.hideandseek.net.payload.world.prop.PropPayload

object Payloads {

    fun register() {
        toServer(HandshakePayload.TYPE, HandshakePayload.CODEC)
        toServer(ModsPayload.TYPE, ModsPayload.CODEC)
        toServer(PurchaseRequestPayload.TYPE, PurchaseRequestPayload.CODEC)
        toServer(MapNeedPayload.TYPE, MapNeedPayload.CODEC)
        toServer(MapViewPayload.TYPE, MapViewPayload.CODEC)
        toServer(MapTeleportPayload.TYPE, MapTeleportPayload.CODEC)
        toServer(ZonePickPayload.TYPE, ZonePickPayload.CODEC)

        toClient(VersionPayload.TYPE, VersionPayload.CODEC)
        toClient(BorderPayload.TYPE, BorderPayload.CODEC)
        toClient(RoundStatePayload.TYPE, RoundStatePayload.CODEC)
        toClient(ClockPayload.TYPE, ClockPayload.CODEC)
        toClient(SeekerStatePayload.TYPE, SeekerStatePayload.CODEC)
        toClient(RadarPayload.TYPE, RadarPayload.CODEC)
        toClient(ScanTagPayload.TYPE, ScanTagPayload.CODEC)
        toClient(ScanWavePayload.TYPE, ScanWavePayload.CODEC)
        toClient(HeatPayload.TYPE, HeatPayload.CODEC)
        toClient(HotColdPayload.TYPE, HotColdPayload.CODEC)
        toClient(BearingPayload.TYPE, BearingPayload.CODEC)
        toClient(TracksPayload.TYPE, TracksPayload.CODEC)
        toClient(RolePayload.TYPE, RolePayload.CODEC)
        toClient(SpottedPayload.TYPE, SpottedPayload.CODEC)
        toClient(VoucherPayload.TYPE, VoucherPayload.CODEC)
        toClient(GlowPayload.TYPE, GlowPayload.CODEC)
        toClient(CrewPayload.TYPE, CrewPayload.CODEC)
        toClient(PropPayload.TYPE, PropPayload.CODEC)
        toClient(DisguisePayload.TYPE, DisguisePayload.CODEC)
        toClient(SplatPayload.TYPE, SplatPayload.CODEC)
        toClient(CloudPayload.TYPE, CloudPayload.CODEC)
        toClient(CooldownPayload.TYPE, CooldownPayload.CODEC)
        toClient(PricesPayload.TYPE, PricesPayload.CODEC)
        toClient(MapMetaPayload.TYPE, MapMetaPayload.CODEC)
        toClient(MapSlicePayload.TYPE, MapSlicePayload.CODEC)
        toClient(ZoneArmPayload.TYPE, ZoneArmPayload.CODEC)
        toClient(CaughtPayload.TYPE, CaughtPayload.CODEC)
        toClient(ZonePayload.TYPE, ZonePayload.CODEC)
        toClient(CeremonyPayload.TYPE, CeremonyPayload.CODEC)
        toClient(IntroPayload.TYPE, IntroPayload.CODEC)
        toClient(CameraPayload.TYPE, CameraPayload.CODEC)
        toClient(TipsyPayload.TYPE, TipsyPayload.CODEC)
        toClient(VideoPayload.TYPE, VideoPayload.CODEC)
        toClient(QuestPayload.TYPE, QuestPayload.CODEC)
        toClient(MomentPayload.TYPE, MomentPayload.CODEC)
        toClient(BeamPayload.TYPE, BeamPayload.CODEC)
        toClient(LanternPayload.TYPE, LanternPayload.CODEC)
        toClient(ScenePayload.TYPE, ScenePayload.CODEC)
        toClient(CreditsPayload.TYPE, CreditsPayload.CODEC)
        toClient(AdminStatePayload.TYPE, AdminStatePayload.CODEC)
        toClient(VoiceStatePayload.TYPE, VoiceStatePayload.CODEC)
        toClient(ClientConfigPayload.TYPE, ClientConfigPayload.CODEC)
        toClient(AbilityLocksPayload.TYPE, AbilityLocksPayload.CODEC)
    }

    private fun <T : CustomPacketPayload> toServer(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec)
    }

    private fun <T : CustomPacketPayload> toClient(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec)
    }
}

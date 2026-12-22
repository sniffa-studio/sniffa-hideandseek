package studio.sniffa.hideandseek.client

import net.fabricmc.api.ClientModInitializer
import studio.sniffa.hideandseek.client.ui.admin.AdminState
import studio.sniffa.hideandseek.client.border.BorderRenderer
import studio.sniffa.hideandseek.client.border.zone.ZoneStorm
import studio.sniffa.hideandseek.client.cinema.Cinema
import studio.sniffa.hideandseek.client.cinema.video.VideoIntro
import studio.sniffa.hideandseek.client.light.beam.SkyBeams
import studio.sniffa.hideandseek.client.light.beam.Spotlights
import studio.sniffa.hideandseek.client.light.lamp.HeldLantern
import studio.sniffa.hideandseek.client.light.lamp.Lanterns
import studio.sniffa.hideandseek.client.map.MapOverlay
import studio.sniffa.hideandseek.client.net.Handshake
import studio.sniffa.hideandseek.client.net.ShopSync
import studio.sniffa.hideandseek.client.net.round.BorderSync
import studio.sniffa.hideandseek.client.net.round.RoundSync
import studio.sniffa.hideandseek.client.net.round.SeekerSync
import studio.sniffa.hideandseek.client.net.world.MapSync
import studio.sniffa.hideandseek.client.net.world.WorldSync
import studio.sniffa.hideandseek.client.prop.Props
import studio.sniffa.hideandseek.client.seeker.radar.ScanPulse
import studio.sniffa.hideandseek.client.seeker.track.CompassRose
import studio.sniffa.hideandseek.client.seeker.track.Footprints
import studio.sniffa.hideandseek.client.seeker.track.HeatMap
import studio.sniffa.hideandseek.client.seeker.track.HotCold
import studio.sniffa.hideandseek.client.setup.Keybindings
import studio.sniffa.hideandseek.client.setup.PackGuard
import studio.sniffa.hideandseek.client.setup.ShaderGuard
import studio.sniffa.hideandseek.client.ui.hud.CaughtScreen
import studio.sniffa.hideandseek.client.ui.hud.QuestLine
import studio.sniffa.hideandseek.client.ui.hud.Warp
import studio.sniffa.hideandseek.client.ui.hud.notice.ScanReadout
import studio.sniffa.hideandseek.client.ui.hud.notice.SpottedWarning
import studio.sniffa.hideandseek.client.ui.hud.notice.ZoneWarning
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHud
import studio.sniffa.hideandseek.client.ui.text.ChristmasTitle
import studio.sniffa.hideandseek.client.ui.title.BackToEvent
import studio.sniffa.hideandseek.client.ui.title.TitleScreenSkin
import studio.sniffa.hideandseek.client.voucher.VoucherGlow
import studio.sniffa.hideandseek.client.voucher.VoucherPop
import studio.sniffa.hideandseek.client.winter.deco.IceMirror
import studio.sniffa.hideandseek.client.winter.drink.Tipsy
import studio.sniffa.hideandseek.client.winter.post.WinterPost
import studio.sniffa.hideandseek.client.winter.sky.ShootingStars
import studio.sniffa.hideandseek.client.winter.sky.WinterSky
import studio.sniffa.hideandseek.client.winter.weather.Breath
import studio.sniffa.hideandseek.client.winter.weather.SnowClouds
import studio.sniffa.hideandseek.client.winter.weather.SnowSplat

object HideAndSeekClient : ClientModInitializer {
	override fun onInitializeClient() {
		installSession()
		installOverlays()
		installNetwork()
		installWorldRendering()
		installEffects()
	}

	private fun installSession() {
		Handshake.install()
		studio.sniffa.hideandseek.client.cinema.scene.SeekerScene.install()
		ShaderGuard.install()
		PackGuard.install()
	}

	private fun installOverlays() {
		RoleHud.install()
		QuestLine.install()
		ScanPulse.install()
		HeatMap.install()
		HotCold.install()
		CompassRose.install()
		TitleScreenSkin.install()
		BackToEvent.install()
		ScanReadout.install()
		SpottedWarning.install()
		ZoneWarning.install()
		ZoneStorm.install()
		SnowSplat.install()
		SnowClouds.install()
		Warp.install()
		CaughtScreen.install()
	}

	private fun installNetwork() {
		Keybindings.install()
		BorderSync.install()
		RoundSync.install()
		SeekerSync.install()
		ShopSync.install()
		WorldSync.install()
		MapSync.install()
	}

	private fun installWorldRendering() {
		IceMirror.install()
		WinterPost.installFog()
		BorderRenderer.install()
		Footprints.install()
		MapOverlay.install()
		Props.install()
		Spotlights.install()
		ShootingStars.install()
		WinterSky.install()
		Breath.install()
	}

	private fun installEffects() {
		studio.sniffa.hideandseek.client.cinema.scene.phone.HeartBubble.install()
		studio.sniffa.hideandseek.client.cinema.scene.tears.TearLayer.install()
		studio.sniffa.hideandseek.client.cinema.CreditsRoll.install()
		VoucherGlow.install()
		VoucherPop.install()
		SkyBeams.install()
		Lanterns.install()
		HeldLantern.install()
		ChristmasTitle.install()
		WinterPost.installGlow()
		Cinema.install()
		Tipsy.install()
		AdminState.install()
		studio.sniffa.hideandseek.client.ui.admin.voice.VoiceState.install()
		studio.sniffa.hideandseek.client.setup.Switches.install()
		VideoIntro.install()
	}
}

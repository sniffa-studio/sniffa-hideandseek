package studio.sniffa.client

import net.fabricmc.api.ClientModInitializer
import studio.sniffa.client.border.BorderRenderer
import studio.sniffa.client.seeker.track.Footprints
import studio.sniffa.client.cinema.Cinema
import studio.sniffa.client.cinema.VideoIntro
import studio.sniffa.client.setup.ShaderGuard
import studio.sniffa.client.setup.Keybindings
import studio.sniffa.client.map.MapOverlay
import studio.sniffa.client.net.BorderSync
import studio.sniffa.client.net.Handshake
import studio.sniffa.client.net.MapSync
import studio.sniffa.client.net.RoundSync
import studio.sniffa.client.net.SeekerSync
import studio.sniffa.client.net.ShopSync
import studio.sniffa.client.net.WorldSync
import studio.sniffa.client.light.fire.Chimneys
import studio.sniffa.client.light.lamp.HeldLantern
import studio.sniffa.client.light.garland.FirRope
import studio.sniffa.client.light.fire.Embers
import studio.sniffa.client.winter.weather.Breath
import studio.sniffa.client.winter.post.ColourGrade
import studio.sniffa.client.winter.post.WinterPost
import studio.sniffa.client.winter.deco.IceMirror
import studio.sniffa.client.winter.sky.ShootingStars
import studio.sniffa.client.winter.sky.WinterSky
import studio.sniffa.client.light.garland.FairyLights
import studio.sniffa.client.winter.deco.Icicles
import studio.sniffa.client.light.lamp.LampGlow
import studio.sniffa.client.ui.deko.DekoKatalog
import studio.sniffa.client.light.beam.SkyBeams
import studio.sniffa.client.light.lamp.Lanterns
import studio.sniffa.client.light.beam.Spotlights
import studio.sniffa.client.voucher.VoucherGlow
import studio.sniffa.client.voucher.VoucherPop
import studio.sniffa.client.ui.text.ChristmasTitle
import studio.sniffa.client.prop.Crows
import studio.sniffa.client.prop.Props
import studio.sniffa.client.seeker.track.CompassRose
import studio.sniffa.client.seeker.track.HeatMap
import studio.sniffa.client.seeker.track.HotCold
import studio.sniffa.client.seeker.radar.ScanPulse
import studio.sniffa.client.ui.hud.CaughtScreen
import studio.sniffa.client.ui.hud.QuestLine
import studio.sniffa.client.ui.hud.RoleHud
import studio.sniffa.client.ui.hud.ScanReadout
import studio.sniffa.client.ui.hud.SpottedWarning
import studio.sniffa.client.ui.hud.Warp
import studio.sniffa.client.ui.hud.ZoneWarning
import studio.sniffa.client.border.zone.ZoneStorm
import studio.sniffa.client.winter.weather.SnowClouds
import studio.sniffa.client.winter.weather.SnowSplat
import studio.sniffa.client.ui.title.BackToEvent
import studio.sniffa.client.ui.title.TitleScreenSkin

object HideandseekClient : ClientModInitializer {
	override fun onInitializeClient() {
		Handshake.install()
		ShaderGuard.install()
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
		Keybindings.install()
		BorderSync.install()
		RoundSync.install()
		SeekerSync.install()
		ShopSync.install()
		WorldSync.install()
		MapSync.install()
		IceMirror.install()
		WinterPost.installFog()
		BorderRenderer.install()
		Footprints.install()
		MapOverlay.install()
		Props.install()
		Crows.install()
		Spotlights.install()
		FairyLights.install()
		LampGlow.install()
		DekoKatalog.install()
		Chimneys.install()
		Icicles.install()
		FirRope.install()
		ShootingStars.install()
		WinterSky.install()
		Breath.install()
		Embers.install()
		VoucherGlow.install()
		VoucherPop.install()
		SkyBeams.install()
		Lanterns.install()
		HeldLantern.install()
		ChristmasTitle.install()
		WinterPost.installGlow()
		ColourGrade.install()
		Cinema.install()
		VideoIntro.install()
	}
}

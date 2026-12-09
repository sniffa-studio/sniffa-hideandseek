package studio.sniffa.client

import net.fabricmc.api.ClientModInitializer
import studio.sniffa.client.border.BorderRenderer
import studio.sniffa.client.radar.Footprints
import studio.sniffa.client.cinema.Cinema
import studio.sniffa.client.cinema.VideoIntro
import studio.sniffa.client.compat.ShaderGuard
import studio.sniffa.client.input.Keybindings
import studio.sniffa.client.map.MapOverlay
import studio.sniffa.client.net.BorderSync
import studio.sniffa.client.net.Handshake
import studio.sniffa.client.net.RoundSync
import studio.sniffa.client.light.Chimneys
import studio.sniffa.client.light.HeldLantern
import studio.sniffa.client.light.FirRope
import studio.sniffa.client.light.Embers
import studio.sniffa.client.snow.Breath
import studio.sniffa.client.snow.ColourGrade
import studio.sniffa.client.snow.WinterPost
import studio.sniffa.client.snow.IceMirror
import studio.sniffa.client.snow.ShootingStars
import studio.sniffa.client.snow.WinterSky
import studio.sniffa.client.light.FairyLights
import studio.sniffa.client.light.Icicles
import studio.sniffa.client.light.LampGlow
import studio.sniffa.client.ui.deko.DekoKatalog
import studio.sniffa.client.light.SkyBeams
import studio.sniffa.client.light.Lanterns
import studio.sniffa.client.light.Spotlights
import studio.sniffa.client.light.VoucherGlow
import studio.sniffa.client.light.VoucherPop
import studio.sniffa.client.ui.text.ChristmasTitle
import studio.sniffa.client.prop.Crows
import studio.sniffa.client.prop.Props
import studio.sniffa.client.radar.CompassRose
import studio.sniffa.client.radar.HeatMap
import studio.sniffa.client.radar.HotCold
import studio.sniffa.client.radar.ScanPulse
import studio.sniffa.client.ui.hud.CaughtScreen
import studio.sniffa.client.ui.hud.QuestLine
import studio.sniffa.client.ui.hud.RoleHud
import studio.sniffa.client.ui.hud.ScanReadout
import studio.sniffa.client.ui.hud.SpottedWarning
import studio.sniffa.client.ui.hud.Warp
import studio.sniffa.client.ui.hud.ZoneWarning
import studio.sniffa.client.zone.ZoneStorm
import studio.sniffa.client.snow.SnowClouds
import studio.sniffa.client.snow.SnowSplat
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

package studio.sniffa.hideandseek.client.ui.admin.page

import io.wispforest.owo.ui.container.FlowLayout
import net.minecraft.network.chat.Component
import studio.sniffa.hideandseek.client.ui.admin.AdminState
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit.Action
import studio.sniffa.hideandseek.client.ui.admin.widget.Kit.Tone
import studio.sniffa.hideandseek.client.ui.theme.Palette

object ActionPages {

    const val ROUND = "Runde"
    const val EXTRAS = "Extras"
    const val SETUP = "Setup"

    fun round(kit: Kit): FlowLayout = kit.page().apply {
        child(kit.section("Runde", "Während die Runde läuft.", listOf(
            Action("Jagd starten", "Verstecken sofort beenden", "hsskip"),
            Action("Fortsetzen", "nach einer Pause", "hsround resume"),
            Action("Runde stoppen", "Siegerehrung folgt", "hsround stop", Tone.DANGER),
        )))
        child(kit.section("Zugang", "Wer reinkommt und wo gewartet wird.", listOf(
            Action("Gate öffnen", "neue dürfen rein", "hsgate open"),
            Action("Gate schließen", "nur wer drin war", "hsgate close"),
            Action("Markt an", "Warten am Markt, Radius 80", "hsmarkt an 80"),
            Action("Markt aus", "kein Warten am Markt", "hsmarkt aus", Tone.QUIET),
            Action("Vorschau an", "Map ansehen, Markt aus", "hspreview an"),
            Action("Vorschau aus", "Markt wieder wie vorher", "hspreview aus"),
        )))
        child(kit.section("Voice-Chat", "Wer gerade sprechen darf.", listOf(
            Action("Nur Bühne", "nur die Liste spricht", "hsvoice bühne"),
            Action("Alle sprechen", "Voice-Chat wieder für alle", "hsvoice alle"),
            Action("Wer spricht?", "Liste, einzeln stumm: Spieler › Mikro", "hsvoice", closes = true),
        )))
        child(kit.section("Show", "Zum Testen, nicht während der Runde.", listOf(
            Action("Handy-Intro ansehen", "nur für dich", "hsscene preview", closes = true),
            Action("Siegerehrung testen", "mit Testnamen", "hspodium test", closes = true),
            Action("Abspann ansehen", "nur für dich", "hscredits play", closes = true),
            Action("Regie-Glow an", "alle leuchten für die Regie", "hsregie glow on"),
            Action("Regie-Glow aus", "", "hsregie glow off", Tone.QUIET),
        )))
    }

    fun extras(kit: Kit): FlowLayout = kit.page().apply {
        child(kit.section("Quests", "Startet da, wo du stehst.", listOf(
            Action("Sprungturm leicht", "4 Blöcke vor dir", "hsquest tower", closes = true),
            Action("Sprungturm schwer", "4 Blöcke vor dir", "hsquest tower-hard", closes = true),
            Action("Kerzenlauf", "Kerzen um dich herum", "hsquest candles", closes = true),
            Action("Geschenk ausliefern", "Start bei dir", "hsquest gift", closes = true),
            Action("Lichterkette", "Laternen um dich herum", "hsquest lights", closes = true),
            Action("Plätzchen", "Ofen bei dir", "hsquest cookies", closes = true),
            Action("Tung Tung Tung", "über die ganze Map", "hsquest tung"),
            Action("Quest stoppen", "die laufende", "hsquest stop", Tone.DANGER),
        )))
        child(kit.section("Bescherung", "Geschenkhaufen für die Verstecker.", listOf(
            Action("Bei mir", "genau wo du stehst", "bescherung hier", closes = true),
            Action("Wo ich hinschaue", "Block im Fadenkreuz", "bescherung", closes = true),
            Action("Irgendwo", "zufällig in der Border", "bescherung random"),
            Action("Alle wegräumen", "jede Bescherung", "bescherung off", Tone.DANGER),
        )))
        child(kit.section("Gutscheine", "Liegt da, wo du stehst.", listOf(
            Action("5 € bei mir", "NoRisk-Gutschein", "voucher place 5 hier", closes = true),
            Action("10 € bei mir", "NoRisk-Gutschein", "voucher place 10 hier", closes = true),
            Action("1 Monat NRC+", "NoRisk-Gutschein", "voucher place plus hier", closes = true),
            Action("Liste", "im Chat", "voucher list", closes = true),
        )))
    }

    fun setup(kit: Kit): FlowLayout = kit.page().apply {
        val active = kit.text("", Palette.MUTED)
        kit.live.add {
            val state = AdminState.latest
            active.text(Component.literal(when {
                state == null -> "Aktiv: unbekannt"
                state.preset.isEmpty() -> "Aktiv: keins  ·  Modus ${state.mode}"
                state.presetChanged -> "Aktiv: ${state.preset}, von Hand geändert  ·  Modus ${state.mode}"
                else -> "Aktiv: ${state.preset}  ·  Modus ${state.mode}"
            }))
        }
        child(kit.section("Presets", "Lädt ein ganzes Setup auf einmal.", listOf(
            Action("Event", "Event-Abend", "hspreset load event confirm"),
            Action("Probe", "Generalprobe mit dem Team", "hspreset load probe confirm"),
            Action("Testing", "Testrunde mit dem Team", "hspreset load testing confirm"),
            Action("Test", "kurze Zeiten, alleine", "hspreset load test confirm"),
            Action("Prüfen", "Ergebnis im Chat", "hspreset check", closes = true),
            Action("Zurück", "vorheriges Setup", "hspreset undo confirm", Tone.DANGER),
        )).apply { child(1, active) })
        child(kit.section("Server", "Modus und Besetzung.", listOf(
            Action("Modus prod", "Statistik zählt, Gutscheine an", "hsmode prod"),
            Action("Modus dev", "Testmodus", "hsmode dev"),
            Action("Besetzung zeigen", "Sucher, Crew, Fest", "hscast", closes = true),
        )))
    }
}

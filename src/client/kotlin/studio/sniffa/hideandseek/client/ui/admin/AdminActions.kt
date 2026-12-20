package studio.sniffa.hideandseek.client.ui.admin

object AdminActions {

    class Action(
        val title: String,
        val detail: String,
        val command: String,
        val closes: Boolean = false,
        val danger: Boolean = false,
        val opens: String? = null,
    )

    class Section(val tab: String, val title: String, val hint: String, val actions: List<Action>)

    const val PLAYERS_TAB = "Spieler"

    val SECTIONS: List<Section> = listOf(
        Section(
            "Ablauf", "Event-Abend", "Von oben nach unten durchgehen.",
            listOf(
                Action("1 · Event-Preset laden", "Besetzung, Map, Runde, Gate", "hspreset load event confirm"),
                Action("2 · Alles prüfen", "Ergebnis im Chat", "hspreset check", closes = true),
                Action("3 · Markt an", "Spieler warten am Markt", "hsmarkt an"),
                Action("4 · Gate öffnen", "Spieler dürfen rein", "hsgate open"),
                Action("5 · Runde starten", "Sucher unter Spieler wählen", "", opens = PLAYERS_TAB),
                Action("6 · Verstecken abkürzen", "nur wenn nötig", "hsskip"),
                Action("7 · Gate schließen", "nur wer drin war", "hsgate close"),
                Action("8 · Runde beenden", "Siegerehrung folgt", "hsround stop", danger = true),
            ),
        ),
        Section(
            "Presets", "Presets", "Lädt ein ganzes Setup auf einmal.",
            listOf(
                Action("Event laden", "Event-Abend", "hspreset load event confirm"),
                Action("Probe laden", "Generalprobe mit dem Team", "hspreset load probe confirm"),
                Action("Test laden", "kurze Zeiten zum Testen", "hspreset load test confirm"),
                Action("Aktives zeigen", "im Chat", "hspreset show", closes = true),
                Action("Prüfen", "Ergebnis im Chat", "hspreset check", closes = true),
                Action("Besetzung zeigen", "Sucher, Crew, Fest", "hscast", closes = true),
                Action("Modus prod", "Event-Setup", "hsmode prod"),
                Action("Modus dev", "Test-Setup", "hsmode dev"),
                Action("Letztes Laden zurück", "vorheriges Setup", "hspreset undo confirm", danger = true),
            ),
        ),
        Section(
            "Quests", "Quests", "Startet genau da, wo du stehst.",
            listOf(
                Action("Sprungturm leicht", "4 Blöcke vor dir", "hsquest tower", closes = true),
                Action("Sprungturm schwer", "4 Blöcke vor dir", "hsquest tower-hard", closes = true),
                Action("Kerzenlauf", "Kerzen um dich herum", "hsquest candles", closes = true),
                Action("Geschenk ausliefern", "Start bei dir", "hsquest gift", closes = true),
                Action("Lichterkette", "Laternen um dich herum", "hsquest lights", closes = true),
                Action("Plätzchen", "Ofen bei dir", "hsquest cookies", closes = true),
                Action("Quest stoppen", "die laufende", "hsquest stop", danger = true),
            ),
        ),
        Section(
            "Geschenke", "Bescherung", "Geschenkhaufen für die Verstecker.",
            listOf(
                Action("Bei mir", "genau wo du stehst", "bescherung hier", closes = true),
                Action("Wo ich hinschaue", "Block im Fadenkreuz", "bescherung", closes = true),
                Action("Irgendwo", "zufällig in der Border", "bescherung random"),
                Action("Alle wegräumen", "jede Bescherung", "bescherung off", danger = true),
            ),
        ),
        Section(
            "Gutscheine", "Gutscheine", "Genau da, wo du stehst.",
            listOf(
                Action("5 € bei mir", "NoRisk-Gutschein", "voucher place 5 hier", closes = true),
                Action("10 € bei mir", "NoRisk-Gutschein", "voucher place 10 hier", closes = true),
                Action("15 € bei mir", "NoRisk-Gutschein", "voucher place 15 hier", closes = true),
                Action("Liste", "im Chat", "voucher list", closes = true),
            ),
        ),
        Section(
            "Runde & Show", "Runde & Show", "Starten: unter Spieler den Sucher wählen.",
            listOf(
                Action("Verstecken überspringen", "Jagd beginnt", "hsskip"),
                Action("Runde fortsetzen", "nach Pause", "hsround resume"),
                Action("Intro testen", "für alle", "hsdebug intro", closes = true),
                Action("Siegerehrung testen", "mit Testnamen", "hspodium test", closes = true),
                Action("Regie-Glow an", "alle leuchten", "hsregie glow on"),
                Action("Regie-Glow aus", "", "hsregie glow off"),
                Action("Markt an", "Wartebereich am Markt", "hsmarkt an"),
                Action("Markt aus", "", "hsmarkt aus"),
                Action("Gate öffnen", "neue dürfen rein", "hsgate open"),
                Action("Gate schließen", "nur wer drin war", "hsgate close"),
                Action("Runde stoppen", "sofort", "hsround stop", danger = true),
            ),
        ),
        Section(
            "Border", "Border", "Grenze der laufenden Runde.",
            listOf(
                Action("Jetzt schrumpfen", "nächster Schritt", "hsborder now"),
                Action("Timer aus", "bleibt stehen", "hsborder time off"),
                Action("Hier zentrieren", "Mitte bei dir", "hsborder here"),
                Action("Radius 50", "", "hsborder set 50"),
                Action("Radius 100", "", "hsborder set 100"),
                Action("Radius 150", "", "hsborder set 150"),
                Action("Radius 250", "", "hsborder set 250"),
                Action("Border aus", "keine Grenze", "hsborder off", danger = true),
            ),
        ),
    )

    val TABS: List<String> = SECTIONS.map { it.tab } + PLAYERS_TAB
}

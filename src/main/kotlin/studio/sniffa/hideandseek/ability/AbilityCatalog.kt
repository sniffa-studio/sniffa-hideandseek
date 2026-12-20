package studio.sniffa.hideandseek.ability

import net.minecraft.world.item.Items
import studio.sniffa.hideandseek.HideAndSeek

object AbilityCatalog {

    val RADAR = Ability(
        id = "radar",
        displayName = "Spürnase",
        description = "Rudolph schnuppert: Du siehst, wie viele Verstecker bis 50 Blöcke weg sind, und sie leuchten kurz. Geschenkpapier schützt davor.",
        side = Side.SEEKER,
        cost = 5,
        cooldownSeconds = 45,
        icon = Items.COMPASS,
        plannedModel = "Kleines Gerät mit Display und Radar-Anzeige",
        sprite = HideAndSeek.id("ability/radar"),
    )

    val FOOTPRINTS = Ability(
        id = "footprints",
        displayName = "Spurenleser",
        description = "Du siehst die Fußspuren aller Verstecker: die von den letzten 30 Sekunden und 20 Sekunden lang alle neuen. Filzpantoffeln schützen davor.",
        side = Side.SEEKER,
        cost = 5,
        cooldownSeconds = 60,
        icon = Items.LEATHER_BOOTS,
        plannedModel = "Leuchtende Abdrücke im Schnee",
        sprite = HideAndSeek.id("ability/fussspuren"),
    )

    val ELYTRA = Ability(
        id = "elytra",
        displayName = "Rentier-Schlitten",
        description = "Du bekommst Flügel und 2 Knallbonbons zum Fliegen. Sind beide weg und du landest, sind auch die Flügel weg. Neue kosten 15 Punkte.",
        side = Side.SEEKER,
        cost = 15,
        cooldownSeconds = 110,
        icon = Items.ELYTRA,
        plannedModel = "Eigene Wings oder kleiner Jetpack",
        sprite = HideAndSeek.id("ability/elytra"),
        restockCost = 15,
    )

    val SWAP = Ability(
        id = "swap",
        displayName = "Wichteln",
        description = "Nur für den Hauptsucher: Du tauschst den Platz mit einem zufälligen Verstecker. Geschenkpapier schützt davor.",
        side = Side.SEEKER,
        cost = 15,
        cooldownSeconds = 120,
        icon = Items.ENDER_EYE,
        plannedModel = "Kugel oder Orb mit Glitch-Effekt",
        sprite = HideAndSeek.id("ability/swap"),
    )

    val DANGER_ZONE = Ability(
        id = "danger_zone",
        displayName = "Schneesturm",
        description = "Nur für den Hauptsucher: Ein Schneesturm zieht über die Karte. Wer nach 2 Minuten noch drin steht, ist raus. Ab dem Endspiel (höchstens 10 Verstecker übrig oder Border unter 130 Blöcken) geht das nicht mehr.",
        side = Side.SEEKER,
        cost = 20,
        cooldownSeconds = 600,
        icon = Items.REDSTONE_BLOCK,
        plannedModel = "Markierungsgerät oder Leuchtfeuer",
        sprite = HideAndSeek.id("ability/dangerzone"),
    )

    val REINFORCEMENT = Ability(
        id = "reinforcement",
        displayName = "Verstärkung",
        description = "Nur für den Hauptsucher: Du suchst dir einen Verstecker aus, der ab sofort mitsucht. Schließt du die Auswahl, bekommst du die Punkte zurück. Einmal pro Runde.",
        side = Side.SEEKER,
        cost = 30,
        cooldownSeconds = 3600,
        icon = Items.PLAYER_HEAD,
        plannedModel = "Wichtel mit Glöckchen",
        sprite = HideAndSeek.id("ability/verstaerkung"),
    )

    val JAMMER = Ability(
        id = "jammer",
        displayName = "Geschenkpapier",
        description = "Du bist gut eingepackt: Wenn der Sucher dich das nächste Mal orten will (Spürnase, Schlittenhund, Wichteln, Grinch), klappt es nicht.",
        side = Side.HIDER,
        cost = 3,
        cooldownSeconds = 30,
        icon = Items.REDSTONE_TORCH,
        plannedModel = "Kleiner Sender mit Antenne",
        sprite = HideAndSeek.id("ability/stoersender"),
    )

    val SNOWMAN_DISGUISE = Ability(
        id = "snowman_disguise",
        displayName = "Frosty-Kostüm",
        description = "60 Sekunden lang siehst du aus wie ein Schneemann. Bleib still stehen, dann fällst du nicht auf.",
        side = Side.HIDER,
        cost = 3,
        cooldownSeconds = 120,
        icon = Items.SNOW_BLOCK,
        plannedModel = "Schneemann-Kostüm",
        sprite = HideAndSeek.id("ability/schneemann_verkleidung"),
    )

    val SNOWBALL = Ability(
        id = "snowball",
        displayName = "Schneeball ins Gesicht",
        description = "Der nächste Sucher, den du siehst (bis 12 Blöcke), bekommt einen Schneeball ins Gesicht. 3 Sekunden lang sieht er fast nichts.",
        side = Side.HIDER,
        cost = 3,
        cooldownSeconds = 60,
        icon = Items.SNOWBALL,
        plannedModel = "Schneeball mit Flugbahn",
        sprite = HideAndSeek.id("ability/schneeball"),
    )

    val SNOW_CLOUD = Ability(
        id = "snow_cloud",
        displayName = "Flockenvorhang",
        description = "Um dich herum schneit es ganz dicht. 10 Sekunden lang kann niemand hineinsehen oder hindurchsehen.",
        side = Side.HIDER,
        cost = 5,
        cooldownSeconds = 60,
        icon = Items.POWDER_SNOW_BUCKET,
        plannedModel = "Pulverschnee-Wolke",
        sprite = HideAndSeek.id("ability/schneewolke"),
    )


    val SLED_DOG = Ability(
        id = "sled_dog",
        displayName = "Schlittenhund",
        description = "Ein Husky sucht den nächsten Verstecker (bis 80 Blöcke), rennt hin und bellt ihn 8 Sekunden an. So lange leuchtet er für dich. Geschenkpapier schützt.",
        side = Side.SEEKER,
        cost = 8,
        cooldownSeconds = 90,
        icon = Items.BONE,
        plannedModel = "Husky mit roter Schleife",
        sprite = HideAndSeek.id("ability/schlittenhund"),
    )

    val MISTLETOE = Ability(
        id = "mistletoe",
        displayName = "Mistelzweig-Falle",
        description = "Du legst eine Falle, die nur Sucher sehen (bis zu 2, je 4 Minuten). Wer hineinläuft, wird 3 Sekunden langsam und leuchtet. Filzpantoffeln schützen.",
        side = Side.SEEKER,
        cost = 3,
        cooldownSeconds = 30,
        icon = Items.AZALEA_LEAVES,
        plannedModel = "Mistelzweig mit Beeren",
        sprite = HideAndSeek.id("ability/mistelzweig"),
    )

    val DECOY = Ability(
        id = "decoy",
        displayName = "Lebkuchen-Doppelgänger",
        description = "Ein Doppelgänger, der aussieht wie du, steht 60 Sekunden lang da. Haut der Sucher drauf, platzt er.",
        side = Side.HIDER,
        cost = 5,
        cooldownSeconds = 120,
        icon = Items.ARMOR_STAND,
        plannedModel = "Lebkuchenmann",
        sprite = HideAndSeek.id("ability/lebkuchen"),
    )

    val BLACK_ICE = Ability(
        id = "black_ice",
        displayName = "Glatteis",
        description = "Der nächste Sucher, den du siehst (bis 16 Blöcke), rutscht 4 Sekunden lang aus und kommt kaum vorwärts.",
        side = Side.HIDER,
        cost = 5,
        cooldownSeconds = 90,
        icon = Items.BLUE_ICE,
        plannedModel = "Eisfläche",
        sprite = HideAndSeek.id("ability/glatteis"),
    )

    val SHRINK = Ability(
        id = "shrink",
        displayName = "Däumling",
        description = "15 Sekunden lang bist du ganz klein und passt durch jede Lücke.",
        side = Side.HIDER,
        cost = 5,
        cooldownSeconds = 120,
        icon = Items.RED_MUSHROOM,
        plannedModel = "Wichtelmütze",
        sprite = HideAndSeek.id("ability/wichtelgroesse"),
    )

    val ICE_BALL = Ability(
        id = "ice_ball",
        displayName = "Eisball",
        description = "Ein Schneeball zum Werfen. Wen du triffst, der friert 2 Sekunden lang ein und leuchtet 5 Sekunden lang für dich.",
        side = Side.SEEKER,
        cost = 5,
        cooldownSeconds = 45,
        icon = Items.SNOWBALL,
        plannedModel = "Eisblauer Schneeball",
        sprite = HideAndSeek.id("ability/eisball"),
    )

    val ANGEL = Ability(
        id = "angel",
        displayName = "Schutzengel",
        description = "Nur einmal pro Runde: Schlägt dich der Sucher, bist du nicht gefangen. Dein Engel schubst dich weg und du rennst 2 Sekunden schneller.",
        side = Side.HIDER,
        cost = 15,
        cooldownSeconds = 300,
        icon = Items.TOTEM_OF_UNDYING,
        plannedModel = "Engel mit Heiligenschein",
        sprite = HideAndSeek.id("ability/schutzengel"),
    )

    val HO_HO_HO = Ability(
        id = "ho_ho_ho",
        displayName = "Ho Ho Ho!",
        description = "Du lachst ganz laut. Alle Verstecker bis 40 Blöcke müssen kichern und leuchten kurz für dich. Filzpantoffeln schützen davor.",
        side = Side.SEEKER,
        cost = 3,
        cooldownSeconds = 45,
        icon = Items.GOAT_HORN,
        plannedModel = "Weihnachtsmann-Lachen",
        sprite = HideAndSeek.id("ability/hohoho"),
    )

    val GRINCH = Ability(
        id = "grinch",
        displayName = "Grinch",
        description = "Du klaust allen Versteckern bis 30 Blöcke ihre Fähigkeiten. 30 Sekunden lang können sie keine benutzen. Geschenkpapier schützt davor.",
        side = Side.SEEKER,
        cost = 5,
        cooldownSeconds = 90,
        icon = Items.SLIME_BALL,
        plannedModel = "Grüne Grinch-Hand",
        sprite = HideAndSeek.id("ability/grinch"),
    )

    val REINDEER_SPRINT = Ability(
        id = "reindeer_sprint",
        displayName = "Kufenturbo",
        description = "10 Sekunden lang rennst du so schnell wie ein Rentier.",
        side = Side.SEEKER,
        cost = 3,
        cooldownSeconds = 40,
        icon = Items.SUGAR,
        plannedModel = "Rentier-Hufe mit Schneestaub",
        sprite = HideAndSeek.id("ability/rentiersprint"),
    )

    val SEEKER_CAM = Ability(
        id = "seeker_cam",
        displayName = "Sucher-Cam",
        description = "15 Sekunden lang siehst du, was der nächste Sucher sieht. Ein Doppelgänger hält deinen Platz. Wird er gefunden, bist du auch gefangen.",
        side = Side.HIDER,
        cost = 3,
        cooldownSeconds = 90,
        icon = Items.SPYGLASS,
        plannedModel = "Kleine Kamera mit rotem Licht",
        sprite = HideAndSeek.id("ability/suchercam"),
    )

    val FELT_SLIPPERS = Ability(
        id = "felt_slippers",
        displayName = "Filzpantoffeln",
        description = "45 Sekunden lang bist du ganz leise und machst keine Fußspuren. Gut, um dein Versteck zu wechseln.",
        side = Side.HIDER,
        cost = 3,
        cooldownSeconds = 60,
        icon = Items.LEATHER_BOOTS,
        plannedModel = "Rote Filzpantoffeln",
        sprite = HideAndSeek.id("ability/filzpantoffeln"),
    )

    val EGGNOG = Ability(
        id = "eggnog",
        displayName = "Eierpunsch",
        description = "Der nächste Sucher, den du siehst (bis 16 Blöcke), wird beschwipst: 6 Sekunden lang torkelt er und sieht alles doppelt.",
        side = Side.HIDER,
        cost = 3,
        cooldownSeconds = 60,
        icon = Items.MILK_BUCKET,
        plannedModel = "Tasse Eierpunsch",
        sprite = HideAndSeek.id("ability/eierpunsch"),
    )

    val SNOW_WALL = Ability(
        id = "snow_wall",
        displayName = "Schneewall",
        description = "Hinter dir wächst eine Schneewand, 3 Blöcke breit und 3 hoch. Nach 6 Sekunden schmilzt sie wieder.",
        side = Side.HIDER,
        cost = 4,
        cooldownSeconds = 45,
        icon = Items.SNOW_BLOCK,
        plannedModel = "Wand aus Schneeblöcken",
        sprite = HideAndSeek.id("ability/schneewall"),
    )

    val LANTERN = Ability(
        id = "lantern",
        displayName = "Laterne",
        description = "45 Sekunden lang trägst du eine Laterne. Damit siehst du in dunklen Ecken mehr.",
        side = Side.SEEKER,
        cost = 4,
        cooldownSeconds = 60,
        icon = Items.LANTERN,
        plannedModel = "Warme Laterne",
        sprite = HideAndSeek.id("ability/laterne"),
    )

    val SEEKER_ABILITIES: List<Ability> = listOf(
        RADAR,
        HO_HO_HO,
        FOOTPRINTS,
        SLED_DOG,
        MISTLETOE,
        LANTERN,
        ICE_BALL,
        GRINCH,
        REINDEER_SPRINT,
        SWAP,
        ELYTRA,
        DANGER_ZONE,
        REINFORCEMENT,
    )

    val HIDER_ABILITIES: List<Ability> = listOf(
        JAMMER,
        SNOWMAN_DISGUISE,
        FELT_SLIPPERS,
        SEEKER_CAM,
        SNOWBALL,
        EGGNOG,
        BLACK_ICE,
        SNOW_WALL,
        SNOW_CLOUD,
        DECOY,
        SHRINK,
        ANGEL,
    )

    fun forSide(side: Side?): List<Ability> = when (side) {
        Side.SEEKER -> SEEKER_ABILITIES
        Side.HIDER -> HIDER_ABILITIES
        null -> emptyList()
    }
}

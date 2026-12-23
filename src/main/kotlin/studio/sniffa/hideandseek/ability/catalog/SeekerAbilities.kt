package studio.sniffa.hideandseek.ability.catalog

import net.minecraft.world.item.Items
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.ability.Ability
import studio.sniffa.hideandseek.ability.Side

object SeekerAbilities {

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
        description = "Du siehst die Fußspuren aller Verstecker bis 50 Blöcke um dich: die der letzten 30 Sekunden und 20 Sekunden lang alle neuen. Frische Spuren leuchten. Filzpantoffeln schützen davor.",
        side = Side.SEEKER,
        cost = 3,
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
        cost = 8,
        cooldownSeconds = 180,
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
        description = "Nur für den Hauptsucher: Du holst einen Verstecker, der 15 Minuten mitsucht. Danach steht er wieder in seinem Versteck und versteckt sich weiter. Schließt du die Auswahl, bekommst du die Punkte zurück. Einmal pro Runde.",
        side = Side.SEEKER,
        cost = 30,
        cooldownSeconds = 3600,
        icon = Items.PLAYER_HEAD,
        plannedModel = "Wichtel mit Glöckchen",
        sprite = HideAndSeek.id("ability/verstaerkung"),
    )

    val SLED_DOG = Ability(
        id = "sled_dog",
        displayName = "Schlittenhund",
        description = "Ein Husky sucht den nächsten Verstecker (bis 80 Blöcke), rennt hin und bellt ihn 8 Sekunden an. So lange leuchtet er für dich. Geschenkpapier schützt.",
        side = Side.SEEKER,
        cost = 8,
        cooldownSeconds = 120,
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

    val ICE_BALL = Ability(
        id = "ice_ball",
        displayName = "Eisball",
        description = "Ein Schneeball zum Werfen. Wen du triffst, der friert 2 Sekunden lang ein und leuchtet 5 Sekunden lang für dich.",
        side = Side.SEEKER,
        cost = 3,
        cooldownSeconds = 45,
        icon = Items.SNOWBALL,
        plannedModel = "Eisblauer Schneeball",
        sprite = HideAndSeek.id("ability/eisball"),
    )

    val HO_HO_HO = Ability(
        id = "ho_ho_ho",
        displayName = "Ho Ho Ho!",
        description = "Du lachst ganz laut. Alle Verstecker bis 40 Blöcke müssen kichern und leuchten kurz für dich. Filzpantoffeln schützen davor.",
        side = Side.SEEKER,
        cost = 5,
        cooldownSeconds = 60,
        icon = Items.GOAT_HORN,
        plannedModel = "Weihnachtsmann-Lachen",
        sprite = HideAndSeek.id("ability/hohoho"),
    )

    val GRINCH = Ability(
        id = "grinch",
        displayName = "Grinch",
        description = "Du klaust allen Versteckern ihre Fähigkeiten, egal wo sie sind. 3 Minuten lang können sie keine benutzen. Geschenkpapier schützt davor.",
        side = Side.SEEKER,
        cost = 15,
        cooldownSeconds = 600,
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

    val ALL: List<Ability> = listOf(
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
}

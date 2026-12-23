package studio.sniffa.hideandseek.ability.catalog

import net.minecraft.world.item.Items
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.ability.Ability
import studio.sniffa.hideandseek.ability.Side

object HiderAbilities {

    val JAMMER = Ability(
        id = "jammer",
        displayName = "Geschenkpapier",
        description = "Du bist gut eingepackt: Wenn der Sucher dich das nächste Mal orten will (Spürnase, Schlittenhund, Wichteln, Grinch), klappt es nicht.",
        side = Side.HIDER,
        cost = 5,
        cooldownSeconds = 180,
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

    val DECOY = Ability(
        id = "decoy",
        displayName = "Lebkuchen-Doppelgänger",
        description = "Ein Doppelgänger, der aussieht wie du, läuft 60 Sekunden lang herum und hüpft. Haut der Sucher drauf, platzt er.",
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

    val ANGEL = Ability(
        id = "angel",
        displayName = "Schutzengel",
        description = "Nur einmal pro Runde: Schlägt dich der Sucher, bist du nicht gefangen. Dein Engel schubst dich weg und du rennst 2 Sekunden schneller.",
        side = Side.HIDER,
        cost = 25,
        cooldownSeconds = 300,
        icon = Items.TOTEM_OF_UNDYING,
        plannedModel = "Engel mit Heiligenschein",
        sprite = HideAndSeek.id("ability/schutzengel"),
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
        description = "Der nächste Sucher, den du siehst (bis 16 Blöcke), wird beschwipst: 8 Sekunden lang torkelt er, sieht alles doppelt und seine Tasten sind vertauscht.",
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

    val ALL: List<Ability> = listOf(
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
}

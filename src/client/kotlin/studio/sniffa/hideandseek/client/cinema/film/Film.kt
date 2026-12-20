package studio.sniffa.hideandseek.client.cinema.film

import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.ui.text.ShineText
import studio.sniffa.hideandseek.client.ui.theme.Palette

class Shot(val eye: Vec3, val look: Vec3)

class Key(val at: Long, val shot: Shot?)

class Caption(
    val at: Long,
    val name: String,
    val detail: String,
    val colour: Int,
    val shine: ShineText.Style? = null,
    val above: String = "",
    val detailColour: Int = Palette.TEXT,
)

class Film(
    val startedAt: Long,
    val keys: List<Key>,
    val captions: List<Caption>,
    val title: String,
    val length: Long,
    val moves: Boolean,
    val barShare: Float,
    val cardMillis: Long = 0L,
    val blur: Boolean = true,
    val flashAt: Long = -1L,
    val scene: Boolean = false,
)

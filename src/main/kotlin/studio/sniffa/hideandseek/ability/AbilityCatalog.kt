package studio.sniffa.hideandseek.ability

import studio.sniffa.hideandseek.ability.catalog.HiderAbilities
import studio.sniffa.hideandseek.ability.catalog.SeekerAbilities

object AbilityCatalog {

    fun forSide(side: Side?): List<Ability> = when (side) {
        Side.SEEKER -> SeekerAbilities.ALL
        Side.HIDER -> HiderAbilities.ALL
        null -> emptyList()
    }
}

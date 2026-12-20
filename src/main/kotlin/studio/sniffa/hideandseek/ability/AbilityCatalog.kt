package studio.sniffa.hideandseek.ability

object AbilityCatalog {

    fun forSide(side: Side?): List<Ability> = when (side) {
        Side.SEEKER -> SeekerAbilities.ALL
        Side.HIDER -> HiderAbilities.ALL
        null -> emptyList()
    }
}

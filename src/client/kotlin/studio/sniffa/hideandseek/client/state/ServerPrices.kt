package studio.sniffa.hideandseek.client.state

import studio.sniffa.hideandseek.ability.Ability
import studio.sniffa.hideandseek.net.payload.shop.PricesPayload

object ServerPrices {

    private var prices: Map<String, PricesPayload.Price> = emptyMap()

    @Volatile
    private var locks: Map<String, String> = emptyMap()

    fun acceptLocks(locks: Map<String, String>) {
        this.locks = locks
    }

    fun locked(ability: Ability): String? = locks[ability.id]

    fun accept(prices: Map<String, PricesPayload.Price>) {
        this.prices = prices
    }

    fun forget() {
        prices = emptyMap()
        locks = emptyMap()
    }

    fun cost(ability: Ability): Int = prices[ability.id]?.cost ?: ability.cost

    fun restockCost(ability: Ability): Int = prices[ability.id]?.restockCost ?: ability.restockCost

    fun cooldownSeconds(ability: Ability): Int = prices[ability.id]?.cooldownSeconds ?: ability.cooldownSeconds
}

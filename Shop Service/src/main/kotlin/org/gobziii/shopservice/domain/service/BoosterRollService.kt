package org.gobziii.shopservice.domain.service

import org.gobziii.shopservice.domain.exception.ValidationException
import org.springframework.stereotype.Component
import kotlin.random.Random

@Component
class BoosterRollService {

    fun roll(
        cardsPerPack: Int,
        guaranteedCards: Int,
        standardEntries: List<WeightedEntry>,
        guaranteedEntries: List<WeightedEntry>,
        random: Random
    ): List<String> {
        if (cardsPerPack <= 0) throw ValidationException("cardsPerPack must be positive")
        if (guaranteedCards < 0 || guaranteedCards > cardsPerPack) {
            throw ValidationException("guaranteedCards must be between 0 and cardsPerPack")
        }

        val result = mutableListOf<String>()
        val standardRolls = cardsPerPack - guaranteedCards

        repeat(standardRolls) {
            result += pickOne(standardEntries, "standard", random)
        }
        repeat(guaranteedCards) {
            result += pickOne(guaranteedEntries, "guaranteed", random)
        }

        result.shuffle(random)
        return result
    }

    private fun pickOne(entries: List<WeightedEntry>, poolName: String, random: Random): String {
        if (entries.isEmpty()) {
            throw ValidationException("Booster $poolName pool is empty")
        }
        val totalWeight = entries.sumOf { it.weight }
        if (totalWeight <= 0) {
            throw ValidationException("Booster $poolName pool has invalid weights")
        }

        var point = random.nextInt(totalWeight)
        for (entry in entries) {
            point -= entry.weight
            if (point < 0) return entry.cardId
        }
        return entries.last().cardId
    }
}

data class WeightedEntry(
    val cardId: String,
    val weight: Int
)


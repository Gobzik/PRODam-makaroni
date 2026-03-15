package org.gobziii.catalogservice.domain.rules

import org.gobziii.catalogservice.domain.model.CardRarity
import org.springframework.stereotype.Component

@Component
class RarityRules {
    fun validate(rarity: CardRarity, top: Int, right: Int, bottom: Int, left: Int) {
        val sideCap = when (rarity) {
            CardRarity.COMMON -> 7
            CardRarity.RARE -> 8
            CardRarity.EPIC -> 9
            CardRarity.LEGENDARY -> 10
        }

        val totalCap = when (rarity) {
            CardRarity.COMMON -> 24
            CardRarity.RARE -> 28
            CardRarity.EPIC -> 32
            CardRarity.LEGENDARY -> 34
        }

        val values = listOf(top, right, bottom, left)
        if (values.any { it > sideCap }) {
            throw IllegalArgumentException("Rarity $rarity allows max side value $sideCap")
        }
        if (values.sum() > totalCap) {
            throw IllegalArgumentException("Rarity $rarity allows max total power $totalCap")
        }
    }
}


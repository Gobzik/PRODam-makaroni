package org.gobziii.catalogservice.domain.rules

import org.gobziii.catalogservice.domain.model.CardRarity
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CatalogRulesTests {
    private val balanceRules = BalanceRules()
    private val rarityRules = RarityRules()
    private val synergyRules = SynergyRules()

    @Test
    fun `balance rules reject out of range side`() {
        assertThrows(IllegalArgumentException::class.java) {
            balanceRules.validateSides(11, 5, 5, 5)
        }
    }

    @Test
    fun `rarity rules reject overpower common card`() {
        assertThrows(IllegalArgumentException::class.java) {
            rarityRules.validate(CardRarity.COMMON, 8, 5, 5, 5)
        }
    }

    @Test
    fun `synergy rules normalize and uppercase`() {
        val tags = synergyRules.normalizeAndValidate(listOf("speed", " city ", "SPEED"))
        assert(tags == listOf("SPEED", "CITY"))
    }
}


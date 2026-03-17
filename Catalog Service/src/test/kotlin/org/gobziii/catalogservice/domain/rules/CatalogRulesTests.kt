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
    fun `balance rules reject side below minimum`() {
        assertThrows(IllegalArgumentException::class.java) {
            balanceRules.validateSides(0, 5, 5, 5)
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

    @Test
    fun `synergy rules reject too many tags`() {
        assertThrows(IllegalArgumentException::class.java) {
            synergyRules.normalizeAndValidate(listOf("A1", "B1", "C1", "D1", "E1", "F1"))
        }
    }

    @Test
    fun `synergy rules reject invalid tag pattern`() {
        assertThrows(IllegalArgumentException::class.java) {
            synergyRules.normalizeAndValidate(listOf("bad-tag"))
        }
    }
}

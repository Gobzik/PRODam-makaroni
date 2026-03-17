package org.gobziii.shopservice.domain.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.random.Random

class BoosterRollServiceTest {
    private val service = BoosterRollService()

    @Test
    fun `roll returns exact number of cards with guaranteed picks`() {
        val cards = service.roll(
            cardsPerPack = 5,
            guaranteedCards = 2,
            standardEntries = listOf(
                WeightedEntry("CARD_001", 50),
                WeightedEntry("CARD_002", 50)
            ),
            guaranteedEntries = listOf(
                WeightedEntry("CARD_007", 100)
            ),
            random = Random(42)
        )

        assertEquals(5, cards.size)
        assertTrue(cards.count { it == "CARD_007" } >= 2)
    }

    @Test
    fun `roll fails when standard pool is empty but required`() {
        assertFailsWith<Exception> {
            service.roll(
                cardsPerPack = 3,
                guaranteedCards = 1,
                standardEntries = emptyList(),
                guaranteedEntries = listOf(WeightedEntry("CARD_005", 1)),
                random = Random(1)
            )
        }
    }
}


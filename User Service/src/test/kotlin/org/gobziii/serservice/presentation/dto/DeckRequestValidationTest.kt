package org.gobziii.serservice.presentation.dto

import jakarta.validation.Validation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DeckRequestValidationTest {
    private val validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `upsert deck request accepts empty card list`() {
        val violations = validator.validate(
            UpsertDeckRequest(
                name = "Draft deck",
                cardIds = emptyList()
            )
        )

        assertTrue(violations.isEmpty())
    }

    @Test
    fun `upsert deck request rejects more than five cards`() {
        val violations = validator.validate(
            UpsertDeckRequest(
                name = "Overflow deck",
                cardIds = listOf("c1", "c2", "c3", "c4", "c5", "c6")
            )
        )

        assertEquals(1, violations.size)
        assertEquals("size must be between 0 and 5", violations.first().message)
    }

    @Test
    fun `upsert player deck request accepts partial deck`() {
        val violations = validator.validate(
            UpsertPlayerDeckRequest(
                name = "Mobile draft",
                cardIds = listOf("CARD_001")
            )
        )

        assertTrue(violations.isEmpty())
    }

    @Test
    fun `upsert player deck request rejects more than five cards`() {
        val violations = validator.validate(
            UpsertPlayerDeckRequest(
                name = "Overflow mobile deck",
                cardIds = listOf("CARD_001", "CARD_002", "CARD_003", "CARD_004", "CARD_005", "CARD_006")
            )
        )

        assertEquals(1, violations.size)
        assertEquals("size must be between 0 and 5", violations.first().message)
    }

    @Test
    fun `add user card request rejects blank card id`() {
        val violations = validator.validate(
            AddUserCardRequest(cardId = "")
        )

        assertEquals(1, violations.size)
        assertEquals("must not be blank", violations.first().message)
    }

    @Test
    fun `add user card request accepts valid card id`() {
        val violations = validator.validate(
            AddUserCardRequest(cardId = "CARD_011")
        )

        assertTrue(violations.isEmpty())
    }
}


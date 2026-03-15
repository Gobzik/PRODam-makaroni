package org.gobziii.catalogservice.application.service

import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.model.CardStatus
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.gobziii.catalogservice.infrastructure.persistence.repository.CardJpaRepository
import org.gobziii.catalogservice.presentation.dto.CreateCardRequest
import org.gobziii.catalogservice.presentation.dto.PatchCardRequest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class CatalogServiceIntegrationTests {
    @Autowired
    lateinit var catalogService: CatalogService

    @Autowired
    lateinit var cardRepository: CardJpaRepository

    @BeforeEach
    fun seed() {
        cardRepository.deleteAll()
        cardRepository.saveAll(
            listOf(
                CardEntity(
                    id = "CARD_001",
                    code = "CARD_001",
                    name = "City Sprinter",
                    description = "Seed card",
                    rarity = CardRarity.COMMON,
                    status = CardStatus.ACTIVE,
                    topPower = 5,
                    rightPower = 6,
                    bottomPower = 3,
                    leftPower = 4,
                    manaCost = 2,
                    synergyTags = "SPEED,CITY"
                ),
                CardEntity(
                    id = "CARD_002",
                    code = "CARD_002",
                    name = "Vault Keeper",
                    description = "Seed card",
                    rarity = CardRarity.COMMON,
                    status = CardStatus.ACTIVE,
                    topPower = 4,
                    rightPower = 3,
                    bottomPower = 6,
                    leftPower = 6,
                    manaCost = 2,
                    synergyTags = "DEFENSE,BANK"
                )
            )
        )
    }

    @Test
    fun `can read seeded card`() {
        val card = catalogService.getCardById("CARD_001")
        assertEquals("CARD_001", card.id)
        assertTrue(card.version >= 1)
    }

    @Test
    fun `patch updates card and increments version`() {
        val before = catalogService.getCardById("CARD_002")
        val updated = catalogService.patchCard(
            "CARD_002",
            PatchCardRequest(
                topPower = 5,
                rightPower = 4,
                bottomPower = 7,
                leftPower = 6,
                reason = "Balance tweak for control decks",
                authorId = "qa-admin"
            )
        )

        assertEquals(before.version + 1, updated.version)
        assertEquals(5, updated.topPower)
        assertEquals(7, updated.bottomPower)
    }

    @Test
    fun `create adds new card with version one`() {
        val created = catalogService.createCard(
            CreateCardRequest(
                id = "CARD_011",
                code = "CARD_011",
                name = "Arena Tactician",
                description = "Control finisher with strong side values.",
                rarity = CardRarity.RARE,
                status = CardStatus.ACTIVE,
                topPower = 7,
                rightPower = 6,
                bottomPower = 7,
                leftPower = 6,
                manaCost = 3,
                synergyTags = listOf("control", "arena")
            )
        )

        assertEquals("CARD_011", created.id)
        assertEquals("CARD_011", created.code)
        assertEquals(1, created.version)
        assertEquals(listOf("CONTROL", "ARENA"), created.synergyTags)
        assertTrue(cardRepository.findById("CARD_011").isPresent)
    }

    @Test
    fun `create fails when id already exists`() {
        val request = CreateCardRequest(
            id = "CARD_001",
            code = "CARD_011",
            name = "Duplicate Id",
            description = "Should fail",
            rarity = CardRarity.COMMON,
            topPower = 5,
            rightPower = 5,
            bottomPower = 4,
            leftPower = 4,
            manaCost = 2
        )

        val ex = assertThrows(IllegalArgumentException::class.java) {
            catalogService.createCard(request)
        }
        assertTrue(ex.message!!.contains("already exists"))
    }

    @Test
    fun `create fails when code already exists`() {
        val request = CreateCardRequest(
            id = "CARD_011",
            code = "CARD_001",
            name = "Duplicate Code",
            description = "Should fail",
            rarity = CardRarity.COMMON,
            topPower = 5,
            rightPower = 5,
            bottomPower = 4,
            leftPower = 4,
            manaCost = 2
        )

        val ex = assertThrows(IllegalArgumentException::class.java) {
            catalogService.createCard(request)
        }
        assertTrue(ex.message!!.contains("already exists"))
    }
}



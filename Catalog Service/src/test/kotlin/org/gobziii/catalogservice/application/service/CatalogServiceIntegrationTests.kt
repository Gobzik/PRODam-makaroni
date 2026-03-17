package org.gobziii.catalogservice.application.service

import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.gobziii.catalogservice.infrastructure.persistence.repository.CardJpaRepository
import org.gobziii.catalogservice.presentation.dto.CreateCardRequest
import org.gobziii.catalogservice.presentation.dto.PatchCardRequest
import org.gobziii.catalogservice.presentation.exception.NotFoundException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.mock.web.MockMultipartFile

@SpringBootTest(properties = ["catalog.storage.enabled=false"])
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
                    name = "City Sprinter",
                    rarity = CardRarity.COMMON,
                    topPower = 5,
                    rightPower = 6,
                    bottomPower = 3,
                    leftPower = 4
                ),
                CardEntity(
                    id = "CARD_002",
                    name = "Vault Keeper",
                    rarity = CardRarity.COMMON,
                    topPower = 4,
                    rightPower = 3,
                    bottomPower = 6,
                    leftPower = 6
                )
            )
        )
    }

    @Test
    fun `can read seeded card`() {
        val card = catalogService.getCardById("CARD_001")
        assertEquals("CARD_001", card.id)
        assertEquals("City Sprinter", card.name)
    }

    @Test
    fun `patch updates card fields`() {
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
        assertEquals(5, updated.topPower)
        assertEquals(7, updated.bottomPower)
    }

    @Test
    fun `create adds new card`() {
        val created = catalogService.createCard(
            CreateCardRequest(
                id = "CARD_011",
                name = "Arena Tactician",
                rarity = CardRarity.RARE,
                topPower = 7,
                rightPower = 6,
                bottomPower = 7,
                leftPower = 6
            )
        )
        assertEquals("CARD_011", created.id)
        assertEquals("Arena Tactician", created.name)
        assertTrue(cardRepository.findById("CARD_011").isPresent)
    }

    @Test
    fun `create fails when id already exists`() {
        val ex = assertThrows(IllegalArgumentException::class.java) {
            catalogService.createCard(CreateCardRequest(
                id = "CARD_001",
                name = "Duplicate",
                rarity = CardRarity.COMMON,
                topPower = 5,
                rightPower = 5,
                bottomPower = 4,
                leftPower = 4
            ))
        }
        assertTrue(ex.message!!.contains("already exists"))
    }

    @Test
    fun `upload artwork fails when storage is disabled`() {
        val file = MockMultipartFile(
            "file",
            "cover.png",
            "image/png",
            byteArrayOf(1, 2, 3)
        )

        val ex = assertThrows(IllegalStateException::class.java) {
            catalogService.uploadCardArtwork("CARD_001", file)
        }
        assertTrue(ex.message!!.contains("disabled"))
    }

    @Test
    fun `delete removes card from catalog`() {
        catalogService.deleteCard("CARD_001")

        assertTrue(cardRepository.findById("CARD_001").isEmpty)
    }

    @Test
    fun `delete missing card throws not found`() {
        val ex = assertThrows(NotFoundException::class.java) {
            catalogService.deleteCard("CARD_999")
        }
        assertTrue(ex.message!!.contains("not found"))
    }

    @Test
    fun `create normalizes id and name by trimming`() {
        val created = catalogService.createCard(
            CreateCardRequest(
                id = "  CARD_020  ",
                name = "  Trim Test  ",
                rarity = CardRarity.RARE,
                topPower = 7,
                rightPower = 6,
                bottomPower = 7,
                leftPower = 6
            )
        )

        assertEquals("CARD_020", created.id)
        assertEquals("Trim Test", created.name)
        assertTrue(cardRepository.findById("CARD_020").isPresent)
    }

    @Test
    fun `create fails when rarity constraints are violated`() {
        val ex = assertThrows(IllegalArgumentException::class.java) {
            catalogService.createCard(
                CreateCardRequest(
                    id = "CARD_030",
                    name = "Too Strong Common",
                    rarity = CardRarity.COMMON,
                    topPower = 8,
                    rightPower = 6,
                    bottomPower = 6,
                    leftPower = 6
                )
            )
        }
        assertTrue(ex.message!!.contains("Rarity COMMON allows max side value"))
    }

    @Test
    fun `patch missing card throws not found`() {
        val ex = assertThrows(NotFoundException::class.java) {
            catalogService.patchCard(
                "CARD_404",
                PatchCardRequest(
                    topPower = 5,
                    rightPower = 5,
                    bottomPower = 5,
                    leftPower = 5,
                    reason = "test",
                    authorId = "qa"
                )
            )
        }
        assertTrue(ex.message!!.contains("not found"))
    }

    @Test
    fun `delete blank card id throws validation error`() {
        val ex = assertThrows(IllegalArgumentException::class.java) {
            catalogService.deleteCard("   ")
        }
        assertTrue(ex.message!!.contains("cardId must not be blank"))
    }
}

package org.gobziii.catalogservice.presentation.controller

import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.gobziii.catalogservice.infrastructure.persistence.repository.CardJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import kotlin.test.assertEquals

@SpringBootTest
@ActiveProfiles("test")
class CatalogControllerIntegrationTest {

    @Autowired
    lateinit var cardRepository: CardJpaRepository

    @BeforeEach
    fun setUp() {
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
                    rarity = CardRarity.RARE,
                    topPower = 7,
                    rightPower = 3,
                    bottomPower = 6,
                    leftPower = 6
                )
            )
        )
    }

    @Test
    fun `cards are saved and retrieved correctly`() {
        val cards = cardRepository.findAll()
        assertEquals(2, cards.size)
        assertEquals("City Sprinter", cards[0].name)
    }

    @Test
    fun `card can be saved and retrieved by id`() {
        val card = cardRepository.findById("CARD_001")
        assertEquals(true, card.isPresent)
        assertEquals("City Sprinter", card.get().name)
        assertEquals(CardRarity.COMMON, card.get().rarity)
    }
}




package org.gobziii.shopservice.presentation.controller

import org.gobziii.shopservice.domain.model.BoosterPoolType
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterDropEntryEntity
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterProductEntity
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterDropEntryJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterProductJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterPurchaseJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import kotlin.test.assertEquals

@SpringBootTest
@ActiveProfiles("test")
class ShopControllerIntegrationTest {

    @Autowired
    lateinit var boosterRepository: BoosterProductJpaRepository

    @Autowired
    lateinit var dropEntryRepository: BoosterDropEntryJpaRepository

    @Autowired
    lateinit var purchaseRepository: BoosterPurchaseJpaRepository

    @BeforeEach
    fun setUp() {
        purchaseRepository.deleteAll()
        dropEntryRepository.deleteAll()
        boosterRepository.deleteAll()

        boosterRepository.save(
            BoosterProductEntity(
                id = "booster-starter",
                name = "Starter Booster",
                description = "Integration booster",
                priceCoins = 100,
                cardsPerPack = 1,
                guaranteedCards = 0,
                enabled = true,
                displayOrder = 1
            )
        )
        dropEntryRepository.save(
            BoosterDropEntryEntity(
                id = "drop-1",
                boosterId = "booster-starter",
                cardId = "gosuslugi",
                poolType = BoosterPoolType.STANDARD,
                weight = 100,
                enabled = true
            )
        )
    }

    @Test
    fun `booster product is saved and retrieved`() {
        val booster = boosterRepository.findById("booster-starter")
        assertEquals(true, booster.isPresent)
        assertEquals("Starter Booster", booster.get().name)
        assertEquals(100, booster.get().priceCoins)
    }

    @Test
    fun `booster drop entry is saved`() {
        val drops = dropEntryRepository.findAll()
        assertEquals(1, drops.size)
        assertEquals("gosuslugi", drops[0].cardId)
        assertEquals(BoosterPoolType.STANDARD, drops[0].poolType)
    }

    @Test
    fun `booster is enabled by default`() {
        val booster = boosterRepository.findById("booster-starter")
        assertEquals(true, booster.get().enabled)
    }
}




package org.gobziii.shopservice.application.service

import org.gobziii.shopservice.domain.exception.ValidationException
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterDropEntryEntity
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterProductEntity
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterDropEntryJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterProductJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterPurchaseJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.EcosystemTaskJpaRepository
import org.gobziii.shopservice.infrastructure.service.CatalogCardDto
import org.gobziii.shopservice.infrastructure.service.CatalogClient
import org.gobziii.shopservice.presentation.dto.UpsertBoosterRequest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class AdminShopServiceTest {

    private val boosterRepository = mock<BoosterProductJpaRepository>()
    private val dropEntryRepository = mock<BoosterDropEntryJpaRepository>()
    private val purchaseRepository = mock<BoosterPurchaseJpaRepository>()
    private val taskRepository = mock<EcosystemTaskJpaRepository>()
    private val catalogClient = mock<CatalogClient>()

    private val service = AdminShopService(
        boosterRepository = boosterRepository,
        boosterDropEntryRepository = dropEntryRepository,
        boosterPurchaseRepository = purchaseRepository,
        taskRepository = taskRepository,
        catalogClient = catalogClient
    )

    @Test
    fun `upsertBooster rejects duplicate cardIds`() {
        val request = validRequest(cardIds = listOf("c1", "c1", "c2"))

        assertThrows<ValidationException> {
            service.upsertBooster(request)
        }
    }

    @Test
    fun `upsertBooster rejects cards missing in catalog`() {
        val request = validRequest(cardIds = listOf("c1", "c2"))
        whenever(catalogClient.fetchCardsByIds(eq(listOf("c1", "c2")))).thenReturn(
            listOf(card("c1"))
        )

        assertThrows<ValidationException> {
            service.upsertBooster(request)
        }
    }

    @Test
    fun `upsertBooster stores configured cards in drop pool`() {
        val request = validRequest(cardIds = listOf("c1", "c2", "c3"), cardsPerPack = 2)

        whenever(catalogClient.fetchCardsByIds(eq(listOf("c1", "c2", "c3")))).thenReturn(
            listOf(card("c1"), card("c2"), card("c3"))
        )
        whenever(boosterRepository.save(any<BoosterProductEntity>())).thenAnswer { it.arguments[0] as BoosterProductEntity }
        whenever(dropEntryRepository.findAllByBoosterIdOrderByPoolTypeAscCardIdAsc(any())).thenReturn(emptyList())

        service.upsertBooster(request)

        verify(dropEntryRepository).deleteAllByBoosterId(any())
        verify(dropEntryRepository).saveAll(any<List<BoosterDropEntryEntity>>())
    }

    @Test
    fun `deleteBooster rejects when purchases exist`() {
        val booster = BoosterProductEntity(
            id = "b1",
            name = "Starter",
            description = null,
            priceCoins = 100,
            cardsPerPack = 2,
            guaranteedCards = 0,
            enabled = true,
            displayOrder = 0
        )
        whenever(boosterRepository.findById("b1")).thenReturn(java.util.Optional.of(booster))
        whenever(purchaseRepository.findAllByBoosterId("b1")).thenReturn(
            listOf(
                org.gobziii.shopservice.infrastructure.persistence.entity.BoosterPurchaseEntity(
                    requestId = "r1",
                    userId = "u1",
                    boosterId = "b1",
                    priceCoins = 100,
                    grantedCardsJson = "[]"
                )
            )
        )

        assertThrows<ValidationException> {
            service.deleteBooster("b1")
        }
        verify(boosterRepository, times(0)).delete(any<BoosterProductEntity>())
    }

    private fun validRequest(cardIds: List<String>, cardsPerPack: Int = 2): UpsertBoosterRequest {
        return UpsertBoosterRequest(
            id = null,
            name = "Starter",
            description = "desc",
            priceCoins = 100,
            cardsPerPack = cardsPerPack,
            cardIds = cardIds,
            guaranteedCards = 0,
            enabled = true,
            displayOrder = 0
        )
    }

    private fun card(id: String): CatalogCardDto {
        return CatalogCardDto(
            id = id,
            name = id,
            rarity = "COMMON",
            topPower = 1,
            rightPower = 1,
            bottomPower = 1,
            leftPower = 1,
            artworkUrl = null,
            element = null
        )
    }
}




package org.gobziii.serservice.application

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import org.gobziii.serservice.application.service.UserEconomyService
import org.gobziii.serservice.domain.exception.ConflictException
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.EconomyOperationEntity
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerProgressEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.EconomyOperationJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.presentation.dto.InternalGrantedCardRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class UserEconomyServiceTest {
    private val objectMapper = ObjectMapper().registerKotlinModule()

    @Test
    fun `applyOperation updates coins and card ownership`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val operationRepository = mock<EconomyOperationJpaRepository>()

        whenever(operationRepository.findById("op-1")).thenReturn(Optional.empty())
        whenever(userRepository.findById("user-1")).thenReturn(Optional.of(testUser("user-1")))
        whenever(progressRepository.findForUpdateByUserId("user-1")).thenReturn(PlayerProgressEntity(userId = "user-1", coins = 100))
        whenever(cardsRepository.findFirstByUserIdAndCardId(eq("user-1"), eq("CARD_001"))).thenReturn(CardOwnershipEntity(userId = "user-1", cardId = "CARD_001", quantity = 1))
        whenever(cardsRepository.save(any<CardOwnershipEntity>())).thenAnswer { it.arguments[0] as CardOwnershipEntity }
        whenever(progressRepository.save(any<PlayerProgressEntity>())).thenAnswer { it.arguments[0] as PlayerProgressEntity }
        whenever(operationRepository.save(any<EconomyOperationEntity>())).thenAnswer { it.arguments[0] as EconomyOperationEntity }

        val service = UserEconomyService(userRepository, progressRepository, cardsRepository, operationRepository, objectMapper)

        val response = service.applyOperation(
            operationId = "op-1",
            userId = "user-1",
            coinsDelta = -50,
            cards = listOf(InternalGrantedCardRequest("CARD_001", 2)),
            requestFingerprint = "fp"
        )

        assertEquals(50, response.coinsBalance)
        assertEquals(1, response.grantedCards.size)
        assertEquals("CARD_001", response.grantedCards.first().cardId)
        assertEquals(2, response.grantedCards.first().quantity)
    }

    @Test
    fun `applyOperation rejects same operation id with different payload`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val operationRepository = mock<EconomyOperationJpaRepository>()

        whenever(operationRepository.findById("op-1")).thenReturn(
            Optional.of(
                EconomyOperationEntity(
                    operationId = "op-1",
                    userId = "user-1",
                    requestFingerprint = "fp-1",
                    coinsDelta = 10,
                    grantedCardsJson = "[]",
                    resultingCoins = 110
                )
            )
        )

        val service = UserEconomyService(userRepository, progressRepository, cardsRepository, operationRepository, objectMapper)

        assertThrows<ConflictException> {
            service.applyOperation(
                operationId = "op-1",
                userId = "user-1",
                coinsDelta = 10,
                cards = emptyList(),
                requestFingerprint = "another-fp"
            )
        }
    }

    private fun testUser(userId: String): UserEntity {
        return UserEntity(
            id = userId,
            email = "test@example.com",
            passwordHash = "hash",
            status = UserStatus.ACTIVE,
            displayName = "Test",
            avatarUrl = null,
            createdAt = Instant.now(),
            updatedAt = Instant.now(),
            lastLoginAt = null
        )
    }
}


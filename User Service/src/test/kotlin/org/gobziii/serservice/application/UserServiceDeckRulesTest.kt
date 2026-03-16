package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.FriendRequestJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.MatchProgressSyncJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerFriendJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.MatchClient
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class UserServiceDeckRulesTest {

    @Test
    fun `createDeck rejects cards missing in catalog`() {
        val deckRepository = mock<DeckJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val catalogClient = mock<CatalogClient>()

        whenever(cardsRepository.findByUserId(eq("u1"))).thenReturn(
            listOf(CardOwnershipEntity(userId = "u1", cardId = "CARD_UNKNOWN", quantity = 1))
        )
        whenever(catalogClient.fetchCardsByIds(any<List<String>>())).thenReturn(emptyList())

        val service = createService(deckRepository, cardsRepository, catalogClient)

        assertThrows<ValidationException> {
            service.createDeck(
                userId = "u1",
                requestId = "req-1",
                request = UpsertDeckRequest(name = "d1", cardIds = listOf("CARD_UNKNOWN"))
            )
        }
    }

    @Test
    fun `deleteDeck rejects deleting last deck`() {
        val deckRepository = mock<DeckJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val catalogClient = mock<CatalogClient>()

        whenever(deckRepository.findByUserId(eq("u1"))).thenReturn(
            listOf(DeckEntity(id = "d1", userId = "u1", name = "Колода 1", cardIds = "CARD_A", isActive = true))
        )

        val service = createService(deckRepository, cardsRepository, catalogClient)

        val ex = assertThrows<ValidationException> {
            service.deleteDeck("u1", "d1", "req-delete")
        }

        assertEquals("Cannot delete the last deck. User must have at least one active deck", ex.message)
    }

    @Test
    fun `deleteDeck promotes another deck when active deck deleted`() {
        val deckRepository = mock<DeckJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val catalogClient = mock<CatalogClient>()

        val active = DeckEntity(id = "d1", userId = "u1", name = "d1", cardIds = "CARD_A", isActive = true)
        val inactive = DeckEntity(id = "d2", userId = "u1", name = "d2", cardIds = "CARD_B", isActive = false)

        whenever(deckRepository.findByUserId(eq("u1"))).thenReturn(listOf(active, inactive))
        whenever(deckRepository.save(any<DeckEntity>())).thenAnswer { it.arguments[0] as DeckEntity }

        val service = createService(deckRepository, cardsRepository, catalogClient)

        service.deleteDeck("u1", "d1", "req-delete")

        verify(deckRepository).delete(active)
        verify(deckRepository).save(inactive)
        assertEquals(true, inactive.isActive)
    }

    private fun createService(
        deckRepository: DeckJpaRepository,
        cardsRepository: CardOwnershipJpaRepository,
        catalogClient: CatalogClient
    ): UserService {
        return UserService(
            userRepository = mock<UserJpaRepository>(),
            deckRepository = deckRepository,
            cardsRepository = cardsRepository,
            progressRepository = mock<PlayerProgressJpaRepository>(),
            matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>(),
            friendRepository = mock<PlayerFriendJpaRepository>(),
            friendRequestRepository = mock<FriendRequestJpaRepository>(),
            refreshTokenRepository = mock<RefreshTokenJpaRepository>(),
            catalogClient = catalogClient,
            matchClient = mock<MatchClient>(),
            auditService = mock<AuditService>()
        )
    }
}


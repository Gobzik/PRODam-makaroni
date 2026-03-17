package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.FriendRequestEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class UserServiceFriendRequestsTest {

    @Test
    fun `addFriend creates request and incoming list returns it`() {
        val userRepository = mock<UserJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()

        val service = createService(
            userRepository = userRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository
        )

        val requesterId = "user-1"
        val recipientId = "user-2"
        val requestedAt = Instant.parse("2026-03-16T10:00:00Z")
        val requester = testUser(requesterId, "Alice")
        val recipient = testUser(recipientId, "Bob")

        whenever(userRepository.findById(eq(requesterId))).thenReturn(Optional.of(requester))
        whenever(userRepository.findById(eq(recipientId))).thenReturn(Optional.of(recipient))
        whenever(userRepository.findFirstByDisplayNameIgnoreCase(eq("Bob"))).thenReturn(Optional.of(recipient))
        whenever(userRepository.findByIdIn(any<List<String>>())).thenReturn(listOf(requester))

        whenever(friendRepository.existsByPlayerIdAndFriendId(eq(requesterId), eq(recipientId))).thenReturn(false)

        whenever(friendRequestRepository.existsByRequesterIdAndRecipientId(eq(recipientId), eq(requesterId))).thenReturn(false)
        whenever(friendRequestRepository.existsByRequesterIdAndRecipientId(eq(requesterId), eq(recipientId))).thenReturn(false)
        whenever(friendRequestRepository.save(any<FriendRequestEntity>())).thenAnswer {
            (it.arguments[0] as FriendRequestEntity).apply { createdAt = requestedAt }
        }
        whenever(friendRequestRepository.findByRecipientId(eq(recipientId))).thenReturn(
            listOf(FriendRequestEntity(requesterId = requesterId, recipientId = recipientId, createdAt = requestedAt))
        )

        val createResponse = service.addFriend(requesterId, "Bob")
        val incoming = service.getIncomingFriendRequests(recipientId)

        assertEquals(requesterId, createResponse.requesterId)
        assertEquals(1, incoming.size)
        assertEquals("Alice", incoming.first().requesterUsername)
        assertEquals(requestedAt, incoming.first().requestedAt)
    }

    @Test
    fun `acceptFriendRequest creates mutual friendship and clears request`() {
        val userRepository = mock<UserJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()

        val service = createService(
            userRepository = userRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository
        )

        val requesterId = "user-1"
        val recipientId = "user-2"

        whenever(userRepository.findById(eq(requesterId))).thenReturn(Optional.of(testUser(requesterId, "Alice")))
        whenever(userRepository.findById(eq(recipientId))).thenReturn(Optional.of(testUser(recipientId, "Bob")))

        whenever(friendRequestRepository.existsByRequesterIdAndRecipientId(eq(requesterId), eq(recipientId))).thenReturn(true)
        whenever(friendRepository.existsByPlayerIdAndFriendId(eq(recipientId), eq(requesterId))).thenReturn(false)
        whenever(friendRepository.existsByPlayerIdAndFriendId(eq(requesterId), eq(recipientId))).thenReturn(false)

        val accepted = service.acceptFriendRequest(recipientId, requesterId)

        assertEquals(requesterId, accepted.userId)
        assertEquals("Alice", accepted.username)
        verify(friendRepository, times(2)).save(any())
        verify(friendRequestRepository).deleteByRequesterIdAndRecipientId(requesterId, recipientId)
        verify(friendRequestRepository).deleteByRequesterIdAndRecipientId(recipientId, requesterId)
    }

    @Test
    fun `removeFriend deletes friendship by friend userId`() {
        val userRepository = mock<UserJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()

        val service = createService(
            userRepository = userRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository
        )

        whenever(friendRepository.existsByPlayerIdAndFriendId(eq("user-1"), eq("user-2"))).thenReturn(true)

        service.removeFriend("user-1", "user-2")

        verify(friendRepository).deleteByPlayerIdAndFriendId("user-1", "user-2")
        verify(friendRepository).deleteByPlayerIdAndFriendId("user-2", "user-1")
    }

    @Test
    fun `removeFriend throws not found when userId is not in friends`() {
        val userRepository = mock<UserJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()

        val service = createService(
            userRepository = userRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository
        )

        whenever(friendRepository.existsByPlayerIdAndFriendId(eq("user-1"), eq("user-404"))).thenReturn(false)

        assertThrows<NotFoundException> {
            service.removeFriend("user-1", "user-404")
        }
    }

    private fun createService(
        userRepository: UserJpaRepository,
        friendRepository: PlayerFriendJpaRepository,
        friendRequestRepository: FriendRequestJpaRepository
    ): UserService {
        return UserService(
            userRepository = userRepository,
            deckRepository = mock<DeckJpaRepository>(),
            cardsRepository = mock<CardOwnershipJpaRepository>(),
            progressRepository = mock<PlayerProgressJpaRepository>(),
            matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>(),
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository,
            refreshTokenRepository = mock<RefreshTokenJpaRepository>(),
            catalogClient = mock<CatalogClient>(),
            matchClient = mock<MatchClient>(),
            auditService = mock<AuditService>()
        )
    }

    private fun testUser(userId: String, displayName: String): UserEntity {
        return UserEntity(
            id = userId,
            email = "$userId@example.com",
            passwordHash = "hash",
            status = UserStatus.ACTIVE,
            displayName = displayName,
            avatarUrl = null,
            createdAt = Instant.now(),
            updatedAt = Instant.now(),
            lastLoginAt = null
        )
    }
}


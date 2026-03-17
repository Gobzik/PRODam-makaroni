package org.gobziii.serservice.application.service

import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.gobziii.serservice.infrastructure.persistence.entity.FriendRequestEntity
import org.gobziii.serservice.infrastructure.persistence.entity.MatchProgressSyncEntity
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerFriendEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.FriendRequestJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.MatchProgressSyncJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerFriendJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.CatalogCardDto
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.MatchClient
import org.gobziii.serservice.presentation.dto.AchievementResponse
import org.gobziii.serservice.presentation.dto.AddUserCardResponse
import org.gobziii.serservice.presentation.dto.FriendResponse
import org.gobziii.serservice.presentation.dto.FriendProfileResponse
import org.gobziii.serservice.presentation.dto.FriendRequestResponse
import org.gobziii.serservice.presentation.dto.InternalMatchProgressSyncRequest
import org.gobziii.serservice.presentation.dto.InternalFriendMatchContextResponse
import org.gobziii.serservice.presentation.dto.LeaderboardEntryResponse
import org.gobziii.serservice.presentation.dto.LeaderboardResponse
import org.gobziii.serservice.presentation.dto.LeaderboardSortBy
import org.gobziii.serservice.presentation.dto.PlayerCardResponse
import org.gobziii.serservice.presentation.dto.PlayerDeckResponse
import org.gobziii.serservice.presentation.dto.PlayerProfileResponse
import org.gobziii.serservice.presentation.dto.PlayerProgressDetailedResponse
import org.gobziii.serservice.presentation.dto.SortDirection
import org.gobziii.serservice.presentation.dto.UserCardCatalogResponse
import org.gobziii.serservice.presentation.dto.DeckResponse
import org.gobziii.serservice.presentation.dto.ProfileResponse
import org.gobziii.serservice.presentation.dto.ProgressResponse
import org.gobziii.serservice.presentation.dto.UpdateProfileRequest
import org.gobziii.serservice.presentation.dto.UpsertPlayerDeckRequest
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import kotlin.math.absoluteValue

@Service
@Transactional
class UserService(
    private val userRepository: UserJpaRepository,
    private val deckRepository: DeckJpaRepository,
    private val cardsRepository: CardOwnershipJpaRepository,
    private val progressRepository: PlayerProgressJpaRepository,
    private val matchProgressSyncRepository: MatchProgressSyncJpaRepository,
    private val friendRepository: PlayerFriendJpaRepository,
    private val friendRequestRepository: FriendRequestJpaRepository,
    private val refreshTokenRepository: RefreshTokenJpaRepository,
    private val catalogClient: CatalogClient,
    private val matchClient: MatchClient,
    private val auditService: AuditService,
    private val seasonService: SeasonService? = null
) {
    private data class LeaderboardCandidate(
        val userId: String,
        val username: String,
        val avatarUrl: String?,
        val rating: Int,
        val wins: Int,
        val losses: Int,
        val winRate: Float,
        val matchesPlayed: Int,
        val level: Int,
        val coins: Int,
        val updatedAt: Instant
    )

    companion object {
        private const val WIN_EXPERIENCE = 50
        private const val DRAW_EXPERIENCE = 20
        private const val LOSS_EXPERIENCE = 10
        private const val LEADERBOARD_MAX_LIMIT = 100
    }

    fun getProfile(userId: String): ProfileResponse {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        return ProfileResponse(user.id, user.email, user.displayName, user.avatarUrl, user.status)
    }

    fun updateProfile(userId: String, requestId: String, request: UpdateProfileRequest): ProfileResponse {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        request.displayName?.let {
            val normalizedDisplayName = it.trim()
            if (userRepository.existsByDisplayNameIgnoreCaseAndIdNot(normalizedDisplayName, userId)) {
                throw ValidationException("Display name is already taken")
            }
            user.displayName = normalizedDisplayName
        }
        request.avatarUrl?.let { user.avatarUrl = it }
        userRepository.save(user)

        auditService.write(userId, requestId, "PROFILE_UPDATED", mapOf("displayName" to user.displayName, "avatarUrl" to user.avatarUrl))
        return getProfile(userId)
    }

    fun getCards(userId: String): List<UserCardCatalogResponse> {
        val owned = cardsRepository.findByUserId(userId)
            .filter { it.quantity > 0 }
            .associate { it.cardId to it.quantity }

        if (owned.isEmpty()) {
            return emptyList()
        }

        val catalogCards = catalogClient.fetchCards(500)
        if (catalogCards.isNotEmpty()) {
            return catalogCards
                .filter { owned.containsKey(it.id) }
                .map { it.toUserCardCatalog() }
        }

        // Fallback, чтобы не терять коллекцию пользователя при временной недоступности каталога.
        return owned.keys.sorted().map { cardId ->
            UserCardCatalogResponse(
                id = cardId,
                name = cardId,
                rarity = "COMMON",
                topPower = 0,
                rightPower = 0,
                bottomPower = 0,
                leftPower = 0,
                artworkUrl = null
            )
        }
    }

    fun addCardToCollection(userId: String, requestId: String, cardId: String): AddUserCardResponse {
        userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }

        if (!catalogClient.cardExists(cardId)) {
            throw ValidationException("Card not found in catalog: $cardId")
        }

        val cardOwnership = cardsRepository.findFirstByUserIdAndCardId(userId, cardId)
            ?: CardOwnershipEntity(userId = userId, cardId = cardId, quantity = 0)

        cardOwnership.quantity += 1
        val saved = cardsRepository.save(cardOwnership)

        auditService.write(
            actorId = userId,
            requestId = requestId,
            eventType = "CARD_ADDED_TO_COLLECTION",
            payload = mapOf("cardId" to cardId, "quantity" to saved.quantity)
        )

        return AddUserCardResponse(cardId = saved.cardId)
    }

    fun getProgress(userId: String): ProgressResponse {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        val progress = progressRepository.findById(userId).orElseThrow { NotFoundException("Progress not found") }
        val cards = cardsRepository.findByUserId(userId)

        return ProgressResponse(
            userId = user.id,
            username = user.displayName,
            avatarUrl = user.avatarUrl,
            rankTitle = rankTitle(progress.rating),
            rating = progress.rating,
            wins = progress.wins,
            losses = progress.losses,
            winRate = calculateWinRate(progress.wins, progress.losses),
            totalCards = cards.sumOf { it.quantity },
            coins = progress.coins,
            matchesPlayed = progress.matchesPlayed,
            level = progress.level,
            experience = progress.experience,
            updatedAt = progress.updatedAt
        )
    }

    fun getLeaderboard(
        usernameQuery: String?,
        minRating: Int?,
        maxRating: Int?,
        minWins: Int? = null,
        maxWins: Int? = null,
        minLevel: Int? = null,
        maxLevel: Int? = null,
        sortByRaw: String,
        sortDirRaw: String,
        limit: Int,
        offset: Int
    ): LeaderboardResponse {
        if (limit !in 1..LEADERBOARD_MAX_LIMIT) {
            throw ValidationException("limit must be in range 1..$LEADERBOARD_MAX_LIMIT")
        }
        if (offset < 0) {
            throw ValidationException("offset must be >= 0")
        }
        if (minRating != null && minRating < 0) {
            throw ValidationException("minRating must be >= 0")
        }
        if (maxRating != null && maxRating < 0) {
            throw ValidationException("maxRating must be >= 0")
        }
        if (minRating != null && maxRating != null && minRating > maxRating) {
            throw ValidationException("minRating must be <= maxRating")
        }
        validateNonNegativeRange("wins", minWins, maxWins)
        validateNonNegativeRange("level", minLevel, maxLevel)

        val sortBy = parseSortBy(sortByRaw)
        val sortDir = parseSortDir(sortDirRaw)
        val normalizedQuery = usernameQuery?.trim()?.takeIf { it.isNotBlank() }

        val allProgress = progressRepository.findAll()
        if (allProgress.isEmpty()) {
            return LeaderboardResponse(
                total = 0,
                limit = limit,
                offset = offset,
                sortBy = sortBy,
                sortDir = sortDir,
                items = emptyList()
            )
        }

        val usersById = userRepository.findByIdIn(allProgress.map { it.userId }.distinct()).associateBy { it.id }

        val filtered = allProgress.asSequence()
            .mapNotNull { progress ->
                val user = usersById[progress.userId] ?: return@mapNotNull null
                LeaderboardCandidate(
                    userId = user.id,
                    username = user.displayName,
                    avatarUrl = user.avatarUrl,
                    rating = progress.rating,
                    wins = progress.wins,
                    losses = progress.losses,
                    winRate = calculateWinRate(progress.wins, progress.losses),
                    matchesPlayed = progress.matchesPlayed,
                    level = progress.level,
                    coins = progress.coins,
                    updatedAt = progress.updatedAt
                )
            }
            .filter { candidate ->
                (normalizedQuery == null || candidate.username.contains(normalizedQuery, ignoreCase = true)) &&
                    (minRating == null || candidate.rating >= minRating) &&
                    (maxRating == null || candidate.rating <= maxRating) &&
                    (minWins == null || candidate.wins >= minWins) &&
                    (maxWins == null || candidate.wins <= maxWins) &&
                    (minLevel == null || candidate.level >= minLevel) &&
                    (maxLevel == null || candidate.level <= maxLevel)
            }
            .toMutableList()

        sortLeaderboard(filtered, sortBy, sortDir)

        val total = filtered.size
        val paged = filtered.drop(offset).take(limit)
        val items = paged.mapIndexed { index, candidate ->
            LeaderboardEntryResponse(
                position = offset + index + 1,
                userId = candidate.userId,
                username = candidate.username,
                avatarUrl = candidate.avatarUrl,
                rankTitle = rankTitle(candidate.rating),
                rating = candidate.rating,
                wins = candidate.wins,
                losses = candidate.losses,
                winRate = candidate.winRate,
                matchesPlayed = candidate.matchesPlayed,
                level = candidate.level,
                coins = candidate.coins,
                updatedAt = candidate.updatedAt
            )
        }

        return LeaderboardResponse(
            total = total,
            limit = limit,
            offset = offset,
            sortBy = sortBy,
            sortDir = sortDir,
            items = items
        )
    }

    fun applyMatchProgressSync(request: InternalMatchProgressSyncRequest) {
        val syncId = "${request.matchId}:${request.playerId}"
        if (matchProgressSyncRepository.existsById(syncId)) {
            return
        }

        userRepository.findById(request.playerId).orElseThrow { NotFoundException("User not found") }
        val progress = progressRepository.findById(request.playerId)
            .orElseThrow { NotFoundException("Progress not found") }

        val winsDelta = request.winsDelta.coerceAtLeast(0)
        val lossesDelta = request.lossesDelta.coerceAtLeast(0)
        val isDraw = winsDelta == 0 && lossesDelta == 0

        progress.rating = request.newRating.coerceAtLeast(0)
        progress.coins = (progress.coins + request.coinsEarned).coerceAtLeast(0)
        progress.matchesPlayed += 1
        progress.wins += winsDelta
        progress.losses += lossesDelta
        progress.currentStreak = when {
            winsDelta > 0 -> progress.currentStreak + 1
            lossesDelta > 0 -> 0
            else -> progress.currentStreak
        }

        val experienceGain = when {
            winsDelta > 0 -> WIN_EXPERIENCE
            isDraw -> DRAW_EXPERIENCE
            else -> LOSS_EXPERIENCE
        }
        progress.experience += experienceGain
        while (progress.experience >= progress.level * 100) {
            progress.experience -= progress.level * 100
            progress.level += 1
        }

        progressRepository.save(progress)
        seasonService?.updatePlayerSeasonStats(
            userId = request.playerId,
            newRating = progress.rating,
            winsDelta = winsDelta,
            lossesDelta = lossesDelta
        )
        matchProgressSyncRepository.save(
            MatchProgressSyncEntity(
                id = syncId,
                matchId = request.matchId,
                playerId = request.playerId
            )
        )
    }

    fun getDecks(userId: String): List<DeckResponse> {
        return ensureAtLeastOneActiveDeck(userId).map { it.toResponse() }
    }

    fun createDeck(userId: String, requestId: String, request: UpsertDeckRequest): DeckResponse {
        validateDeckCardsForUser(userId, request.cardIds)
        val existingDecks = deckRepository.findByUserId(userId)
        val created = deckRepository.save(
            DeckEntity(
                userId = userId,
                name = request.name,
                cardIds = request.cardIds.joinToString(","),
                isActive = existingDecks.none { it.isActive }
            )
        )
        auditService.write(userId, requestId, "DECK_CREATED", mapOf("deckId" to created.id))
        return created.toResponse()
    }

    fun updateDeck(userId: String, deckId: String, requestId: String, request: UpsertDeckRequest): DeckResponse {
        val deck = deckRepository.findById(deckId).orElseThrow { NotFoundException("Deck not found") }
        if (deck.userId != userId) throw NotFoundException("Deck not found")
        validateDeckCardsForUser(userId, request.cardIds)

        deck.name = request.name
        deck.cardIds = request.cardIds.joinToString(",")
        val updated = deckRepository.save(deck)

        auditService.write(userId, requestId, "DECK_UPDATED", mapOf("deckId" to updated.id))
        return updated.toResponse()
    }

    fun activateDeck(userId: String, deckId: String, requestId: String): DeckResponse {
        val decks = ensureAtLeastOneActiveDeck(userId)
        val target = decks.firstOrNull { it.id == deckId } ?: throw NotFoundException("Deck not found")

        decks.forEach { it.isActive = it.id == deckId }
        deckRepository.saveAll(decks)

        auditService.write(userId, requestId, "DECK_ACTIVATED", mapOf("deckId" to target.id))
        return target.toResponse()
    }

    fun deleteDeck(userId: String, deckId: String, requestId: String) {
        val decks = deckRepository.findByUserId(userId)
        val deck = decks.firstOrNull { it.id == deckId } ?: throw NotFoundException("Deck not found")

        if (decks.size == 1) {
            throw ValidationException("Cannot delete the last deck. User must have at least one active deck")
        }

        val remaining = decks.filter { it.id != deckId }
        deckRepository.delete(deck)
        if (deck.isActive) {
            val newActive = remaining.first()
            newActive.isActive = true
            deckRepository.save(newActive)
        }
        auditService.write(userId, requestId, "DECK_DELETED", mapOf("deckId" to deckId))
    }

    fun getPlayerProfile(playerId: String): PlayerProfileResponse {
        val user = userRepository.findById(playerId).orElseThrow { NotFoundException("User not found") }
        val progress = progressRepository.findById(playerId).orElseThrow { NotFoundException("Progress not found") }
        val cards = cardsRepository.findByUserId(playerId)

        return PlayerProfileResponse(
            id = stableNumericId(user.id),
            username = user.displayName,
            avatarUrl = user.avatarUrl,
            rank = progress.level,
            rankTitle = rankTitle(progress.rating),
            rating = progress.rating,
            wins = progress.wins,
            losses = progress.losses,
            winRate = calculateWinRate(progress.wins, progress.losses),
            totalCards = cards.sumOf { it.quantity },
            coins = progress.coins,
            matchesPlayed = progress.matchesPlayed
        )
    }

    fun getPlayerCards(playerId: String): List<PlayerCardResponse> {
        val owned = cardsRepository.findByUserId(playerId).associate { it.cardId to it.quantity }
        val catalogCards = catalogClient.fetchCards(500)
        if (catalogCards.isNotEmpty()) {
            return catalogCards.map { card ->
                card.toPlayerCard(isLocked = (owned[card.id] ?: 0) <= 0)
            }
        }

        return owned.keys.sorted().map { cardId ->
            PlayerCardResponse(
                id = cardId,
                name = cardId,
                top = 5,
                bottom = 5,
                left = 5,
                right = 5,
                rarity = "COMMON",
                isLocked = false
            )
        }
    }

    fun getPlayerDecks(playerId: String): List<PlayerDeckResponse> {
        val cardsById = getPlayerCards(playerId).associateBy { it.id }
        return deckRepository.findByUserId(playerId).map { deck ->
            PlayerDeckResponse(
                id = stableNumericId(deck.id),
                name = deck.name,
                cards = deck.cardIds.split(",").filter { it.isNotBlank() }.map { cardId ->
                    cardsById[cardId] ?: PlayerCardResponse(
                        id = cardId,
                        name = cardId,
                        top = 5,
                        bottom = 5,
                        left = 5,
                        right = 5,
                        rarity = "COMMON",
                        isLocked = false
                    )
                }
            )
        }
    }

    fun createPlayerDeck(playerId: String, requestId: String, request: UpsertPlayerDeckRequest): PlayerDeckResponse {
        createDeck(playerId, requestId, UpsertDeckRequest(name = request.name, cardIds = request.cardIds))
        return getPlayerDecks(playerId).maxByOrNull { it.id } ?: throw NotFoundException("Deck not found")
    }

    fun updatePlayerDeck(playerId: String, deckNumericId: Long, requestId: String, request: UpsertPlayerDeckRequest): PlayerDeckResponse {
        val internalDeckId = resolveDeckIdByNumeric(playerId, deckNumericId)
        updateDeck(playerId, internalDeckId, requestId, UpsertDeckRequest(name = request.name, cardIds = request.cardIds))
        return getPlayerDecks(playerId).firstOrNull { it.id == deckNumericId } ?: throw NotFoundException("Deck not found")
    }

    fun deletePlayerDeck(playerId: String, deckNumericId: Long, requestId: String) {
        val internalDeckId = resolveDeckIdByNumeric(playerId, deckNumericId)
        deleteDeck(playerId, internalDeckId, requestId)
    }

    fun getPlayerProgress(playerId: String): PlayerProgressDetailedResponse {
        val progress = progressRepository.findById(playerId).orElseThrow { NotFoundException("Progress not found") }
        val experienceToNext = ((progress.level * 100) - progress.experience).coerceAtLeast(0)
        return PlayerProgressDetailedResponse(
            level = progress.level,
            experience = progress.experience,
            experienceToNext = experienceToNext,
            totalMatches = progress.matchesPlayed,
            winRate = calculateWinRate(progress.wins, progress.losses),
            currentStreak = progress.currentStreak,
            achievements = buildAchievements(progress.wins, progress.matchesPlayed, progress.currentStreak)
        )
    }

    fun getFriends(playerId: String): List<FriendResponse> {
        val links = friendRepository.findByPlayerId(playerId)
        val friendsById = userRepository.findByIdIn(links.map { it.friendId }).associateBy { it.id }
        return links.mapNotNull { link ->
            val friend = friendsById[link.friendId] ?: return@mapNotNull null
            FriendResponse(
                userId = friend.id,
                username = friend.displayName,
                avatarUrl = friend.avatarUrl,
                status = resolveFriendStatus(friend.id, friend.lastLoginAt)
            )
        }
    }

    fun addFriend(playerId: String, username: String): FriendRequestResponse {
        val user = userRepository.findById(playerId).orElseThrow { NotFoundException("User not found") }
        val normalizedUsername = username.trim()
        val target = userRepository.findFirstByDisplayNameIgnoreCase(normalizedUsername)
            .orElseThrow { NotFoundException("Friend not found") }

        if (target.id == user.id) {
            throw ValidationException("Cannot add yourself as friend")
        }
        if (friendRepository.existsByPlayerIdAndFriendId(playerId, target.id)) {
            throw ValidationException("Target player is already in your friends list")
        }
        if (friendRequestRepository.existsByRequesterIdAndRecipientId(target.id, playerId)) {
            throw ValidationException("Incoming friend request already exists. Accept it from requests list")
        }
        if (friendRequestRepository.existsByRequesterIdAndRecipientId(playerId, target.id)) {
            throw ValidationException("Friend request already sent")
        }

        val request = friendRequestRepository.save(
            FriendRequestEntity(
                requesterId = playerId,
                recipientId = target.id
            )
        )

        return FriendRequestResponse(
            requesterId = user.id,
            requesterUsername = user.displayName,
            requesterAvatarUrl = user.avatarUrl,
            requestedAt = request.createdAt
        )
    }

    fun getIncomingFriendRequests(playerId: String): List<FriendRequestResponse> {
        userRepository.findById(playerId).orElseThrow { NotFoundException("User not found") }

        val requests = friendRequestRepository.findByRecipientId(playerId)
            .sortedByDescending { it.createdAt }
        if (requests.isEmpty()) {
            return emptyList()
        }

        val requestersById = userRepository.findByIdIn(requests.map { it.requesterId }).associateBy { it.id }
        return requests.mapNotNull { request ->
            val requester = requestersById[request.requesterId] ?: return@mapNotNull null
            FriendRequestResponse(
                requesterId = requester.id,
                requesterUsername = requester.displayName,
                requesterAvatarUrl = requester.avatarUrl,
                requestedAt = request.createdAt
            )
        }
    }

    fun acceptFriendRequest(playerId: String, requesterId: String): FriendResponse {
        userRepository.findById(playerId).orElseThrow { NotFoundException("User not found") }
        val requester = userRepository.findById(requesterId).orElseThrow { NotFoundException("Friend not found") }

        if (playerId == requesterId) {
            throw ValidationException("Cannot accept your own friend request")
        }
        if (!friendRequestRepository.existsByRequesterIdAndRecipientId(requesterId, playerId)) {
            throw NotFoundException("Friend request not found")
        }

        if (!friendRepository.existsByPlayerIdAndFriendId(playerId, requesterId)) {
            friendRepository.save(PlayerFriendEntity(playerId = playerId, friendId = requesterId))
        }
        if (!friendRepository.existsByPlayerIdAndFriendId(requesterId, playerId)) {
            friendRepository.save(PlayerFriendEntity(playerId = requesterId, friendId = playerId))
        }

        friendRequestRepository.deleteByRequesterIdAndRecipientId(requesterId, playerId)
        friendRequestRepository.deleteByRequesterIdAndRecipientId(playerId, requesterId)

        return FriendResponse(
            userId = requester.id,
            username = requester.displayName,
            avatarUrl = requester.avatarUrl,
            status = resolveFriendStatus(requester.id, requester.lastLoginAt)
        )
    }

    fun getFriendProfile(playerId: String, friendId: String): FriendProfileResponse {
        ensureFriends(playerId, friendId)
        val profile = getPlayerProfile(friendId)
        return FriendProfileResponse(
            id = profile.id,
            userId = friendId,
            username = profile.username,
            avatarUrl = profile.avatarUrl,
            rankTitle = profile.rankTitle,
            rating = profile.rating,
            wins = profile.wins,
            losses = profile.losses,
            winRate = profile.winRate,
            matchesPlayed = profile.matchesPlayed
        )
    }

    fun buildInternalFriendMatchContext(challengerId: String, friendId: String): InternalFriendMatchContextResponse {
        ensureFriends(challengerId, friendId)

        val challengerDeck = requireActiveBattleDeck(challengerId)
        val friendDeck = requireActiveBattleDeck(friendId)

        val challengerMmr = progressRepository.findById(challengerId)
            .orElseThrow { NotFoundException("Progress not found") }
            .rating
        val friendMmr = progressRepository.findById(friendId)
            .orElseThrow { NotFoundException("Progress not found") }
            .rating

        return InternalFriendMatchContextResponse(
            challengerDeckId = challengerDeck.id,
            challengerDeckCards = deckCardIds(challengerDeck),
            challengerMmr = challengerMmr,
            friendDeckId = friendDeck.id,
            friendDeckCards = deckCardIds(friendDeck),
            friendMmr = friendMmr
        )
    }

    fun removeFriend(playerId: String, friendId: String) {
        if (!friendRepository.existsByPlayerIdAndFriendId(playerId, friendId)) {
            throw NotFoundException("Friend not found")
        }
        friendRepository.deleteByPlayerIdAndFriendId(playerId, friendId)
        friendRepository.deleteByPlayerIdAndFriendId(friendId, playerId)
    }

    fun deleteCurrentUser(userId: String, requestId: String) {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }

        auditService.write(userId, requestId, "ACCOUNT_DELETED", mapOf("userId" to userId))

        friendRepository.deleteByPlayerIdOrFriendId(userId, userId)
        friendRequestRepository.deleteByRequesterIdOrRecipientId(userId, userId)
        deckRepository.deleteByUserId(userId)
        cardsRepository.deleteByUserId(userId)
        refreshTokenRepository.deleteByUserId(userId)
        progressRepository.deleteById(userId)
        userRepository.delete(user)
    }

    private fun validateCardOwnership(userId: String, cardIds: List<String>) {
        if (cardIds.isEmpty()) return
        val ownedCardIds = cardsRepository.findByUserId(userId)
            .filter { it.quantity > 0 }
            .map { it.cardId }
            .toSet()
        val missing = cardIds.filter { it !in ownedCardIds }
        if (missing.isNotEmpty()) {
            throw ValidationException("Cards not in your collection: $missing")
        }
    }

    private fun validateDeckCardsForUser(userId: String, cardIds: List<String>) {
        validateCardsExistInCatalog(cardIds)
        validateCardOwnership(userId, cardIds)
    }

    private fun validateCardsExistInCatalog(cardIds: List<String>) {
        if (cardIds.isEmpty()) return
        val requested = cardIds.toSet()
        val existing = catalogClient.fetchCardsByIds(requested.toList()).map { it.id }.toSet()
        val missing = requested.filter { it !in existing }
        if (missing.isNotEmpty()) {
            throw ValidationException("Cards not found in catalog: $missing")
        }
    }

    private fun ensureAtLeastOneActiveDeck(userId: String): List<DeckEntity> {
        val decks = deckRepository.findByUserId(userId)
        if (decks.isEmpty()) return decks

        if (decks.none { it.isActive }) {
            val firstDeck = decks.first()
            firstDeck.isActive = true
            deckRepository.save(firstDeck)
            return decks.map { if (it.id == firstDeck.id) firstDeck else it }
        }

        return decks
    }

    private fun ensureFriends(playerId: String, friendId: String) {
        userRepository.findById(playerId).orElseThrow { NotFoundException("User not found") }
        userRepository.findById(friendId).orElseThrow { NotFoundException("Friend not found") }
        if (!friendRepository.existsByPlayerIdAndFriendId(playerId, friendId)) {
            throw ValidationException("Target player is not in your friends list")
        }
    }

    private fun requireActiveBattleDeck(userId: String): DeckEntity {
        val deck = ensureAtLeastOneActiveDeck(userId).firstOrNull { it.isActive }
            ?: throw ValidationException("Active deck not found")
        val cardIds = deckCardIds(deck)
        if (cardIds.size != 5) {
            throw ValidationException("Active deck must contain exactly 5 cards")
        }
        if (cardIds.distinct().size != cardIds.size) {
            throw ValidationException("Active deck must contain unique cards")
        }

        val ownedIds = cardsRepository.findByUserId(userId)
            .filter { it.quantity > 0 }
            .map { it.cardId }
            .toSet()
        val locked = cardIds.filter { it !in ownedIds }
        if (locked.isNotEmpty()) {
            throw ValidationException("Active deck contains locked cards: $locked")
        }

        validateCardsExistInCatalog(cardIds)
        return deck
    }

    private fun deckCardIds(deck: DeckEntity): List<String> {
        return deck.cardIds.split(",").filter { it.isNotBlank() }
    }

    private fun DeckEntity.toResponse(): DeckResponse {
        return DeckResponse(
            id = id,
            name = name,
            cardIds = cardIds.split(",").filter { it.isNotBlank() },
            isActive = isActive
        )
    }

    private fun CatalogCardDto.toPlayerCard(isLocked: Boolean): PlayerCardResponse {
        return PlayerCardResponse(
            id = id,
            name = name,
            top = topPower,
            bottom = bottomPower,
            left = leftPower,
            right = rightPower,
            rarity = rarity,
            isLocked = isLocked
        )
    }

    private fun CatalogCardDto.toUserCardCatalog(): UserCardCatalogResponse {
        return UserCardCatalogResponse(
            id = id,
            name = name,
            rarity = rarity,
            topPower = topPower,
            rightPower = rightPower,
            bottomPower = bottomPower,
            leftPower = leftPower,
            artworkUrl = artworkUrl
        )
    }

    private fun calculateWinRate(wins: Int, losses: Int): Float {
        val total = wins + losses
        if (total == 0) return 0.0f
        return ((wins * 10000.0f) / total).toInt() / 100.0f
    }

    private fun rankTitle(rating: Int): String {
        return when {
            rating >= 1800 -> "Diamond"
            rating >= 1500 -> "Platinum"
            rating >= 1300 -> "Gold"
            rating >= 1100 -> "Silver"
            else -> "Bronze"
        }
    }

    private fun parseSortBy(sortByRaw: String): LeaderboardSortBy {
        val normalized = sortByRaw.trim().uppercase()
        return try {
            LeaderboardSortBy.valueOf(normalized)
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                "Unsupported sortBy '$sortByRaw'. Allowed: ${LeaderboardSortBy.entries.joinToString(", ")}" 
            )
        }
    }

    private fun parseSortDir(sortDirRaw: String): SortDirection {
        val normalized = sortDirRaw.trim().uppercase()
        return try {
            SortDirection.valueOf(normalized)
        } catch (_: IllegalArgumentException) {
            throw ValidationException("Unsupported sortDir '$sortDirRaw'. Allowed: ASC, DESC")
        }
    }

    private fun sortLeaderboard(
        candidates: MutableList<LeaderboardCandidate>,
        sortBy: LeaderboardSortBy,
        sortDir: SortDirection
    ) {
        val comparator = when (sortBy) {
            LeaderboardSortBy.RATING -> compareBy<LeaderboardCandidate> { it.rating }
            LeaderboardSortBy.WINS -> compareBy<LeaderboardCandidate> { it.wins }
            LeaderboardSortBy.LOSSES -> compareBy<LeaderboardCandidate> { it.losses }
            LeaderboardSortBy.WIN_RATE -> compareBy<LeaderboardCandidate> { it.winRate }
            LeaderboardSortBy.MATCHES_PLAYED -> compareBy<LeaderboardCandidate> { it.matchesPlayed }
            LeaderboardSortBy.LEVEL -> compareBy<LeaderboardCandidate> { it.level }
            LeaderboardSortBy.COINS -> compareBy<LeaderboardCandidate> { it.coins }
            LeaderboardSortBy.UPDATED_AT -> compareBy<LeaderboardCandidate> { it.updatedAt }
        }
            .thenBy { it.username.lowercase() }
            .thenBy { it.userId }

        if (sortDir == SortDirection.DESC) {
            candidates.sortWith(comparator.reversed())
        } else {
            candidates.sortWith(comparator)
        }
    }

    private fun validateNonNegativeRange(name: String, min: Int?, max: Int?) {
        if (min != null && min < 0) {
            throw ValidationException("min${name.replaceFirstChar { it.uppercase() }} must be >= 0")
        }
        if (max != null && max < 0) {
            throw ValidationException("max${name.replaceFirstChar { it.uppercase() }} must be >= 0")
        }
        if (min != null && max != null && min > max) {
            throw ValidationException("min${name.replaceFirstChar { it.uppercase() }} must be <= max${name.replaceFirstChar { it.uppercase() }}")
        }
    }

    private fun resolveDeckIdByNumeric(playerId: String, deckNumericId: Long): String {
        return deckRepository.findByUserId(playerId)
            .firstOrNull { stableNumericId(it.id) == deckNumericId }
            ?.id
            ?: throw NotFoundException("Deck not found")
    }

    private fun buildAchievements(wins: Int, matchesPlayed: Int, currentStreak: Int): List<AchievementResponse> {
        return listOf(
            AchievementResponse("first_win", "Первая победа", "Выиграйте первый матч", wins >= 1),
            AchievementResponse("veteran_10", "Ветеран", "Сыграйте 10 матчей", matchesPlayed >= 10),
            AchievementResponse("streak_3", "На серии", "Соберите серию из 3 побед", currentStreak >= 3)
        )
    }

    private fun resolveFriendStatus(friendId: String, lastLoginAt: Instant?): String {
        if (matchClient.hasActiveMatch(friendId)) return "IN_GAME"
        if (lastLoginAt == null) return "OFFLINE"
        return if (Duration.between(lastLoginAt, Instant.now()).toMinutes() <= 5) "ONLINE" else "OFFLINE"
    }

    private fun stableNumericId(value: String): Long {
        return value.hashCode().toLong().absoluteValue + 1L
    }
}


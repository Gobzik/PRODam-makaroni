package org.gobziii.matchservice.application.service

import com.fasterxml.jackson.annotation.JsonAlias
import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Service
class MatchDeckResolverService(
    @Value("\${match.user.base-url:http://localhost:8082}") baseUrl: String,
    @Value("\${match.user.internal-token:local-internal-token}") private val internalToken: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    fun resolveMatchmakingContext(authorizationHeader: String): ResolvedMatchmakingContext {
        return try {
            val type = object : ParameterizedTypeReference<List<UserDeckResponse>>() {}
            val decks = client.get()
                .uri("/api/v1/decks")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(type)
                .orEmpty()

            val deck = decks.firstOrNull { it.isActive }
                ?: throw MatchmakingException("Active deck not found")

            if (deck.cardIds.size != 5) {
                throw MatchmakingException("Active deck must contain exactly 5 cards")
            }

            if (deck.cardIds.distinct().size != deck.cardIds.size) {
                throw MatchmakingException("Active deck must contain unique cards")
            }

            val cardsType = object : ParameterizedTypeReference<List<UserOwnedCardResponse>>() {}
            val unlockedCardIds = client.get()
                .uri("/api/v1/cards")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(cardsType)
                .orEmpty()
                .map { it.id }
                .toSet()

            val lockedCardsInDeck = deck.cardIds.filter { it !in unlockedCardIds }
            if (lockedCardsInDeck.isNotEmpty()) {
                throw MatchmakingException("Active deck contains locked cards: $lockedCardsInDeck")
            }

            val progress = client.get()
                .uri("/api/v1/progress")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(UserProgressResponse::class.java)
                ?: throw MatchmakingException("Unable to load user progress")

            ResolvedMatchmakingContext(
                deckId = deck.id,
                deckCards = deck.cardIds,
                mmr = progress.rating
            )
        } catch (ex: MatchmakingException) {
            throw ex
        } catch (ex: RestClientResponseException) {
            log.warn(
                "Failed to resolve matchmaking context from user service, status={}, body={}",
                ex.statusCode.value(),
                ex.responseBodyAsString
            )
            throw MatchmakingException("Unable to load active deck or rating (user service status ${ex.statusCode.value()})")
        } catch (ex: Exception) {
            log.warn("Failed to resolve matchmaking context from user service: {}", ex.message)
            throw MatchmakingException("Unable to load active deck or rating")
        }
    }

    fun resolveFriendMatchContext(challengerId: String, friendId: String): ResolvedFriendContext {
        return try {
            val response = client.post()
                .uri("/api/v1/internal/social/friend-match-context")
                .header("X-Internal-Token", internalToken)
                .body(FriendMatchContextRequest(challengerId = challengerId, friendId = friendId))
                .retrieve()
                .body(FriendMatchContextResponse::class.java)
                ?: throw MatchmakingException("Unable to resolve friend match context")

            validateDeckForBattle(response.challengerDeckCards)
            validateDeckForBattle(response.friendDeckCards)

            ResolvedFriendContext(
                challengerDeckId = response.challengerDeckId,
                challengerDeckCards = response.challengerDeckCards,
                challengerMmr = response.challengerMmr,
                friendDeckId = response.friendDeckId,
                friendDeckCards = response.friendDeckCards,
                friendMmr = response.friendMmr
            )
        } catch (ex: MatchmakingException) {
            throw ex
        } catch (ex: RestClientResponseException) {
            log.warn(
                "Failed to resolve friend context from user service, status={}, body={}",
                ex.statusCode.value(),
                ex.responseBodyAsString
            )
            throw MatchmakingException("Unable to load friend match context (user service status ${ex.statusCode.value()})")
        } catch (ex: Exception) {
            log.warn("Failed to resolve friend context from user service: {}", ex.message)
            throw MatchmakingException("Unable to load friend match context")
        }
    }

    private fun validateDeckForBattle(cardIds: List<String>) {
        if (cardIds.size != 5) {
            throw MatchmakingException("Active deck must contain exactly 5 cards")
        }
        if (cardIds.distinct().size != cardIds.size) {
            throw MatchmakingException("Active deck must contain unique cards")
        }
    }
}

data class UserDeckResponse(
    val id: String,
    val name: String,
    val cardIds: List<String>,
    @JsonAlias("active", "isActive")
    val isActive: Boolean
)

data class UserProgressResponse(
    val rating: Int
)

data class UserOwnedCardResponse(
    val id: String
)

data class ResolvedMatchmakingContext(
    val deckId: String,
    val deckCards: List<String>,
    val mmr: Int
)

data class FriendMatchContextRequest(
    val challengerId: String,
    val friendId: String
)

data class FriendMatchContextResponse(
    val challengerDeckId: String,
    val challengerDeckCards: List<String>,
    val challengerMmr: Int,
    val friendDeckId: String,
    val friendDeckCards: List<String>,
    val friendMmr: Int
)

data class ResolvedFriendContext(
    val challengerDeckId: String,
    val challengerDeckCards: List<String>,
    val challengerMmr: Int,
    val friendDeckId: String,
    val friendDeckCards: List<String>,
    val friendMmr: Int
)


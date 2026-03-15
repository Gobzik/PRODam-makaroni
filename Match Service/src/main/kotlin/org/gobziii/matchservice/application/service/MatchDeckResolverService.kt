package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Service
class MatchDeckResolverService(
    @Value("\${match.user.base-url:http://localhost:8082}") baseUrl: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    fun resolveDeckCards(deckId: String, authorizationHeader: String): List<String> {
        return try {
            val type = object : ParameterizedTypeReference<List<UserDeckResponse>>() {}
            val decks = client.get()
                .uri("/api/v1/decks")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(type)
                .orEmpty()

            val deck = decks.firstOrNull { it.id == deckId }
                ?: throw MatchmakingException("Deck not found: $deckId")

            if (deck.cardIds.size != 5) {
                throw MatchmakingException("Deck must contain exactly 5 cards: $deckId")
            }

            deck.cardIds
        } catch (ex: MatchmakingException) {
            throw ex
        } catch (ex: RestClientResponseException) {
            log.warn(
                "Failed to resolve deck {} from user service, status={}, body={}",
                deckId,
                ex.statusCode.value(),
                ex.responseBodyAsString
            )
            throw MatchmakingException("Unable to load deck by id: $deckId (user service status ${ex.statusCode.value()})")
        } catch (ex: Exception) {
            log.warn("Failed to resolve deck {} from user service: {}", deckId, ex.message)
            throw MatchmakingException("Unable to load deck by id: $deckId")
        }
    }
}

data class UserDeckResponse(
    val id: String,
    val name: String,
    val cardIds: List<String>,
    val isActive: Boolean
)


package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.presentation.dto.MoveCardDTO
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import java.util.concurrent.ConcurrentHashMap

@Service
class MatchCatalogCardService(
    @Value("\${match.catalog.base-url:http://localhost:8083}") baseUrl: String
) : MatchCardStatsProvider {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()
    private val cache = ConcurrentHashMap<String, MoveCardDTO>()

    fun resolve(cardId: String): MoveCardDTO? {
        cache[cardId]?.let { return it }
        return try {
            val card = client.get()
                .uri("/api/v1/cards/{id}", cardId)
                .retrieve()
                .body(CatalogCardResponse::class.java)
                ?.toMoveCard()
            if (card != null) {
                cache[cardId] = card
            }
            card
        } catch (ex: Exception) {
            log.warn("Failed to resolve card {} from catalog: {}", cardId, ex.message)
            null
        }
    }

    override fun resolveAll(cardIds: Collection<String>): Map<String, MoveCardDTO> {
        val unresolved = cardIds.filterNot { cache.containsKey(it) }
        if (unresolved.isEmpty()) {
            return cardIds.mapNotNull { id -> cache[id]?.let { id to it } }.toMap()
        }

        try {
            val type = object : ParameterizedTypeReference<List<CatalogCardResponse>>() {}
            val cards = client.get()
                .uri { builder ->
                    builder.path("/api/v1/cards/batch")
                        .queryParam("ids", unresolved.joinToString(","))
                        .build()
                }
                .retrieve()
                .body(type)
                .orEmpty()
                .map { it.toMoveCard() }
                .associateBy { it.id }
            cache.putAll(cards)
        } catch (ex: Exception) {
            log.warn("Failed to batch resolve cards from catalog: {}", ex.message)
            // Fallback: resolve each card individually
            unresolved.forEach { cardId ->
                try {
                    resolve(cardId)
                } catch (fallbackEx: Exception) {
                    log.warn("Failed to resolve card {} individually: {}", cardId, fallbackEx.message)
                }
            }
        }

        return cardIds.mapNotNull { id -> cache[id]?.let { id to it } }.toMap()
    }

    private fun CatalogCardResponse.toMoveCard(): MoveCardDTO {
        return MoveCardDTO(
            id = id,
            name = name,
            top = topPower,
            bottom = bottomPower,
            left = leftPower,
            right = rightPower,
            rarity = rarity,
            element = element
        )
    }
}

data class CatalogCardResponse(
    val id: String,
    val name: String,
    val rarity: String,
    val topPower: Int,
    val rightPower: Int,
    val bottomPower: Int,
    val leftPower: Int,
    val element: String? = null
)

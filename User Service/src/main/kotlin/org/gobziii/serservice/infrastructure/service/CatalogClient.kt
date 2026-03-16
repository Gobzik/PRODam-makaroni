package org.gobziii.serservice.infrastructure.service

import org.gobziii.serservice.domain.exception.CatalogUnavailableException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Component
class CatalogClient(
    @Value("\${users.catalog.base-url:http://localhost:8083}")
    baseUrl: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    fun fetchCards(limit: Int = 100): List<CatalogCardDto> {
        return try {
            val type = object : ParameterizedTypeReference<List<CatalogCardDto>>() {}
            client.get()
                .uri { builder ->
                    builder.path("/api/v1/cards")
                        .queryParam("limit", limit)
                        .queryParam("offset", 0)
                        .build()
                }
                .retrieve()
                .body(type)
                ?: emptyList()
        } catch (ex: Exception) {
            log.warn("Failed to fetch catalog cards: {}", ex.message)
            emptyList()
        }
    }

    fun fetchCardsByIds(ids: List<String>): List<CatalogCardDto> {
        if (ids.isEmpty()) return emptyList()
        return try {
            val type = object : ParameterizedTypeReference<List<CatalogCardDto>>() {}
            client.get()
                .uri { builder ->
                    val b = builder.path("/api/v1/cards/batch")
                    ids.forEach { b.queryParam("ids", it) }
                    b.build()
                }
                .retrieve()
                .body(type)
                ?: emptyList()
        } catch (ex: Exception) {
            log.warn("Failed to fetch catalog cards by ids {}: {}", ids, ex.message)
            emptyList()
        }
    }

    fun cardExists(cardId: String): Boolean {
        return try {
            val card = client.get()
                .uri("/api/v1/cards/{id}", cardId)
                .retrieve()
                .body(CatalogCardDto::class.java)
            card != null
        } catch (ex: RestClientResponseException) {
            if (ex.statusCode.value() == 404) {
                return false
            }
            log.warn("Catalog returned error for card {}: {}", cardId, ex.message)
            throw CatalogUnavailableException("Catalog service is unavailable")
        } catch (ex: Exception) {
            log.warn("Catalog request failed for card {}: {}", cardId, ex.message)
            throw CatalogUnavailableException("Catalog service is unavailable")
        }
    }
}

data class CatalogCardDto(
    val id: String,
    val name: String,
    val rarity: String,
    val topPower: Int,
    val rightPower: Int,
    val bottomPower: Int,
    val leftPower: Int,
    val artworkUrl: String?
)


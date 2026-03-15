package org.gobziii.serservice.infrastructure.service

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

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



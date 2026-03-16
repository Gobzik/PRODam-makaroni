package org.gobziii.shopservice.infrastructure.service

import org.gobziii.shopservice.config.ShopProperties
import org.gobziii.shopservice.domain.exception.CatalogUnavailableException
import org.slf4j.LoggerFactory
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Component
class CatalogClient(
    shopProperties: ShopProperties
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(shopProperties.catalog.baseUrl).build()

    fun fetchCardsByIds(ids: List<String>): List<CatalogCardDto> {
        if (ids.isEmpty()) return emptyList()
        return try {
            val type = object : ParameterizedTypeReference<List<CatalogCardDto>>() {}
            client.get()
                .uri { builder ->
                    val uri = builder.path("/api/v1/cards/batch")
                    ids.forEach { uri.queryParam("ids", it) }
                    uri.build()
                }
                .retrieve()
                .body(type)
                ?: emptyList()
        } catch (ex: RestClientResponseException) {
            log.warn("Catalog request failed with status {}: {}", ex.statusCode, ex.responseBodyAsString)
            throw CatalogUnavailableException("Catalog service is unavailable")
        } catch (ex: Exception) {
            log.warn("Catalog request failed: {}", ex.message)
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
    val artworkUrl: String? = null,
    val element: String? = null
)


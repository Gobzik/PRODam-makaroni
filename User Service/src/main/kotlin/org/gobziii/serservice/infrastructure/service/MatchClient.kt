package org.gobziii.serservice.infrastructure.service

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class MatchClient(
    @Value("\${users.match.base-url:http://localhost:8080}")
    baseUrl: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    fun hasActiveMatch(playerId: String): Boolean {
        return try {
            val type = object : ParameterizedTypeReference<List<Any>>() {}
            val matches = client.get()
                .uri("/api/v1/matches/active/{playerId}", playerId)
                .retrieve()
                .body(type)
                ?: emptyList()
            matches.isNotEmpty()
        } catch (ex: Exception) {
            log.warn("Failed to check active matches for {}: {}", playerId, ex.message)
            false
        }
    }
}


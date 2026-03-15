package org.gobziii.matchservice.application.service

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class TripleTriadBotClient(
    @Value("\${match.bot.base-url:http://localhost:8000}") baseUrl: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    @Suppress("UNCHECKED_CAST")
    fun requestBotDeck(playerDeck: List<String>): List<String> {
        return try {
            val payload = mapOf("playerDeck" to playerDeck)
            val response = client.post()
                .uri("/pve/new-game")
                .body(payload)
                .retrieve()
                .body(Map::class.java)
                ?: emptyMap<String, Any>()

            val botDeck = response["botDeck"] as? List<*>
            val parsedDeck = botDeck?.mapNotNull { it?.toString() }.orEmpty()
            if (parsedDeck.size == 5) parsedDeck else fallbackDeck(playerDeck)
        } catch (ex: Exception) {
            log.warn("Failed to initialize PvE game with bot API: {}", ex.message)
            fallbackDeck(playerDeck)
        }
    }

    private fun fallbackDeck(playerDeck: List<String>): List<String> {
        return if (playerDeck.size >= 5) playerDeck.shuffled().take(5) else playerDeck
    }
}


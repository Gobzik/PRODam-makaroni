package org.gobziii.matchservice.infrastructure.service

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class UserProgressSyncClient(
    @Value("\${match.user.base-url:http://localhost:8082}") baseUrl: String,
    @Value("\${match.user.internal-token:local-internal-token}") private val internalToken: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    fun syncMatchResult(request: UserProgressSyncRequest) {
        try {
            client.post()
                .uri("/api/v1/internal/progress/match-result")
                .header("X-Internal-Token", internalToken)
                .body(request)
                .retrieve()
                .toBodilessEntity()
        } catch (ex: Exception) {
            log.warn(
                "Failed to sync progress for matchId={}, playerId={}: {}",
                request.matchId,
                request.playerId,
                ex.message
            )
        }
    }
}

data class UserProgressSyncRequest(
    val matchId: String,
    val playerId: String,
    val newRating: Int,
    val coinsEarned: Int,
    val winsDelta: Int,
    val lossesDelta: Int
)


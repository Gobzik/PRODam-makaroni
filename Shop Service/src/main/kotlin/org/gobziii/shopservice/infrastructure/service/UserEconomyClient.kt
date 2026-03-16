package org.gobziii.shopservice.infrastructure.service

import org.gobziii.shopservice.config.ShopProperties
import org.gobziii.shopservice.domain.exception.ConflictException
import org.gobziii.shopservice.domain.exception.UserEconomyUnavailableException
import org.gobziii.shopservice.domain.exception.ValidationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatusCode
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Component
class UserEconomyClient(
    shopProperties: ShopProperties
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val internalToken = shopProperties.user.internalToken
    private val client = RestClient.builder().baseUrl(shopProperties.user.baseUrl).build()

    fun applyOperation(request: InternalEconomyOperationRequest): InternalEconomyOperationResponse {
        return try {
            client.post()
                .uri("/api/v1/internal/economy/apply")
                .header("X-Internal-Token", internalToken)
                .body(request)
                .retrieve()
                .body(InternalEconomyOperationResponse::class.java)
                ?: throw UserEconomyUnavailableException("User economy response is empty")
        } catch (ex: RestClientResponseException) {
            log.warn("User economy call failed with status {}: {}", ex.statusCode, ex.responseBodyAsString)
            when {
                ex.statusCode.value() == 400 -> throw ValidationException(ex.responseBodyAsString.ifBlank { "Economy validation failed" })
                ex.statusCode.value() == 409 -> throw ConflictException(ex.responseBodyAsString.ifBlank { "Economy operation conflict" })
                ex.statusCode.isSameCodeAs(HttpStatusCode.valueOf(401)) -> throw UserEconomyUnavailableException("User economy rejected internal token")
                else -> throw UserEconomyUnavailableException("User service is unavailable")
            }
        } catch (ex: Exception) {
            log.warn("User economy request failed: {}", ex.message)
            throw UserEconomyUnavailableException("User service is unavailable")
        }
    }
}

data class InternalEconomyOperationRequest(
    val operationId: String,
    val userId: String,
    val coinsDelta: Int,
    val cards: List<InternalEconomyGrantedCardRequest>,
    val requestFingerprint: String
)

data class InternalEconomyGrantedCardRequest(
    val cardId: String,
    val quantity: Int
)

data class InternalEconomyOperationResponse(
    val operationId: String,
    val userId: String,
    val coinsBalance: Int,
    val grantedCards: List<InternalEconomyGrantedCardResponse>,
    val applied: Boolean
)

data class InternalEconomyGrantedCardResponse(
    val cardId: String,
    val quantity: Int
)


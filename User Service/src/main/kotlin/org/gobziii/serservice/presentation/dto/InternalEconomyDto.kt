package org.gobziii.serservice.presentation.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "Внутренний idempotent-запрос на применение экономической операции")
data class InternalEconomyOperationRequest(
    @field:NotBlank
    @field:Size(max = 128)
    val operationId: String,
    @field:NotBlank
    @field:Size(max = 64)
    val userId: String,
    val coinsDelta: Int,
    @field:Valid
    val cards: List<InternalGrantedCardRequest> = emptyList(),
    @field:NotBlank
    @field:Size(max = 512)
    val requestFingerprint: String
)

@Schema(description = "Выдача карты во внутренней операции")
data class InternalGrantedCardRequest(
    @field:NotBlank
    @field:Size(max = 64)
    val cardId: String,
    val quantity: Int
)

@Schema(description = "Внутренний ответ экономической операции")
data class InternalEconomyOperationResponse(
    val operationId: String,
    val userId: String,
    val coinsBalance: Int,
    val grantedCards: List<InternalGrantedCardResponse>,
    val applied: Boolean
)

@Schema(description = "Карта, выданная внутренней экономической операцией")
data class InternalGrantedCardResponse(
    val cardId: String,
    val quantity: Int
)


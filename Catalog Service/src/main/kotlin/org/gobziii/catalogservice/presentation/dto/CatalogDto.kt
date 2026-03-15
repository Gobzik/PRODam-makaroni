package org.gobziii.catalogservice.presentation.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.model.CardStatus
import java.time.Instant

data class CardResponse(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
    val rarity: CardRarity,
    val status: CardStatus,
    val topPower: Int,
    val rightPower: Int,
    val bottomPower: Int,
    val leftPower: Int,
    val manaCost: Int,
    val artworkUrl: String?,
    val synergyTags: List<String>,
    val version: Long,
    val updatedAt: Instant
)

data class CreateCardRequest(
    @field:NotBlank
    @field:Size(max = 64)
    val id: String,
    @field:NotBlank
    @field:Size(max = 64)
    val code: String,
    @field:NotBlank
    @field:Size(max = 128)
    val name: String,
    @field:NotBlank
    @field:Size(max = 2000)
    val description: String,
    val rarity: CardRarity,
    val status: CardStatus = CardStatus.ACTIVE,
    @field:Min(1)
    @field:Max(10)
    val topPower: Int,
    @field:Min(1)
    @field:Max(10)
    val rightPower: Int,
    @field:Min(1)
    @field:Max(10)
    val bottomPower: Int,
    @field:Min(1)
    @field:Max(10)
    val leftPower: Int,
    @field:Min(0)
    @field:Max(20)
    val manaCost: Int,
    @field:Size(max = 512)
    val artworkUrl: String? = null,
    val synergyTags: List<String> = emptyList()
)

data class PatchCardRequest(
    @field:Size(max = 128)
    val name: String? = null,
    @field:Size(max = 2000)
    val description: String? = null,
    val rarity: CardRarity? = null,
    val status: CardStatus? = null,
    @field:Min(1)
    @field:Max(10)
    val topPower: Int? = null,
    @field:Min(1)
    @field:Max(10)
    val rightPower: Int? = null,
    @field:Min(1)
    @field:Max(10)
    val bottomPower: Int? = null,
    @field:Min(1)
    @field:Max(10)
    val leftPower: Int? = null,
    @field:Min(0)
    @field:Max(20)
    val manaCost: Int? = null,
    @field:Size(max = 512)
    val artworkUrl: String? = null,
    val synergyTags: List<String>? = null,
    @field:NotBlank
    @field:Size(max = 256)
    val reason: String,
    @field:NotBlank
    @field:Size(max = 64)
    val authorId: String
)

data class ErrorResponse(
    val code: String,
    val message: String,
    val timestamp: Instant = Instant.now()
)


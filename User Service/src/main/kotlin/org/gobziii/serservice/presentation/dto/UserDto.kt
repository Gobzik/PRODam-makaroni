package org.gobziii.serservice.presentation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.gobziii.serservice.domain.model.UserStatus
import java.time.Instant

data class ProfileResponse(
    val userId: String,
    val phone: String,
    val displayName: String,
    val avatarUrl: String?,
    val status: UserStatus
)

data class UpdateProfileRequest(
    @field:Size(min = 2, max = 32)
    val displayName: String?,
    val avatarUrl: String?
)

data class DeckResponse(
    val id: String,
    val name: String,
    val cardIds: List<String>,
    val isActive: Boolean
)

data class UpsertDeckRequest(
    @field:NotBlank
    @field:Size(max = 64)
    val name: String,
    @field:Size(min = 5, max = 5)
    val cardIds: List<String>
)

data class CardOwnershipResponse(
    val cardId: String,
    val quantity: Int
)

data class ProgressResponse(
    val rating: Int,
    val level: Int,
    val experience: Int,
    val updatedAt: Instant
)

data class AuditEventResponse(
    val id: String,
    val actorId: String?,
    val requestId: String,
    val eventType: String,
    val payloadJson: String,
    val createdAt: Instant
)


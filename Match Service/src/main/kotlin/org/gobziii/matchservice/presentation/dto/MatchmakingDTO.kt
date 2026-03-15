package org.gobziii.matchservice.presentation.dto

data class MatchmakingResponseDTO(
    val status: String,
    val matchId: String?,
    val message: String?
)
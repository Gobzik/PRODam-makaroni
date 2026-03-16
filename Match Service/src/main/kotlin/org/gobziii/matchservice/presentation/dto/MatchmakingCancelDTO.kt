package org.gobziii.matchservice.presentation.dto

data class CancelMatchmakingRequestDTO(
    val playerId: String
)

data class CancelMatchmakingResponseDTO(
    val status: String,
    val message: String
)


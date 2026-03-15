package org.gobziii.matchservice.presentation.dto

data class PersistMatchResultRequestDTO(
    val playerId: String
)

data class PersistMatchResultResponseDTO(
    val newRating: Int,
    val coinsEarned: Int,
    val ratingChange: Int,
    val newWins: Int,
    val newLosses: Int
)


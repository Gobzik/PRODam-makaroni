package org.gobziii.matchservice.presentation.dto

import org.gobziii.matchservice.domain.model.MatchGameMode

data class MatchFindRequestDTO(
    val gameMode: MatchGameMode = MatchGameMode.MATCHMAKING,
    val friendId: String? = null
)

data class MatchmakingResponseDTO(
    val status: String,
    val matchId: String?,
    val message: String?,
    val gameMode: MatchGameMode? = null
)
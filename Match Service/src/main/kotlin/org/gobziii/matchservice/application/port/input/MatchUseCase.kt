package org.gobziii.matchservice.application.port.input

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move

interface MatchUseCase {
    fun findMatch(request: MatchmakingRequest): String
    fun cancelMatchmaking(playerId: String): Boolean
    fun makeMove(matchId: String, move: Move): Match
    fun getMatch(matchId: String): Match
    fun getPlayerActiveMatches(playerId: String): List<Match>
    fun cancelMatch(matchId: String, playerId: String): Match
    fun finishMatch(matchId: String): Match
    fun processExpiredTurns()
    fun handlePlayerConnected(playerId: String)
    fun handlePlayerDisconnected(playerId: String)
}
package org.gobziii.matchservice.application.port.output

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.Move

interface MessagePublisher {
    fun publishMatchFound(matchId: String, playerId: String, opponentId: String)
    fun publishMoveMade(matchId: String, newMove: Move, updatedMatch: Match)
    fun publishMatchFinished(matchId: String, result: Any)
    fun publishError(playerId: String, error: String)
}


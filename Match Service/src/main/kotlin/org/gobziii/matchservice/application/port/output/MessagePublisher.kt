package org.gobziii.matchservice.application.port.output

interface MessagePublisher {
    fun publishMatchFound(matchId: String, playerId: String, opponentId: String)
    fun publishMoveMade(matchId: String, move: Any)
    fun publishMatchFinished(matchId: String, result: Any)
    fun publishError(playerId: String, error: String)

}
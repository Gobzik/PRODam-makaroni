package org.gobziii.matchservice.application.port.output

import org.gobziii.matchservice.domain.model.MatchmakingRequest

interface MatchmakingQueue {
    fun addToQueue(request: MatchmakingRequest)
    fun removeFromQueue(playerId: String): Boolean
    fun findOpponent(request: MatchmakingRequest): MatchmakingRequest?
    fun getQueueSize(): Int
    fun clearQueue()
}
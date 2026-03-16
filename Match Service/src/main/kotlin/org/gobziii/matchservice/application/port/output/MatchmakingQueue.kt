package org.gobziii.matchservice.application.port.output

import org.gobziii.matchservice.domain.model.MatchmakingRequest
import java.time.Instant

interface MatchmakingQueue {
    fun addToQueue(request: MatchmakingRequest)
    fun removeFromQueue(playerId: String): Boolean
    fun findOpponent(request: MatchmakingRequest): MatchmakingRequest?
    fun findQueuedBefore(threshold: Instant, limit: Int = 100): List<MatchmakingRequest>
    fun getQueueSize(): Int
    fun clearQueue()
}
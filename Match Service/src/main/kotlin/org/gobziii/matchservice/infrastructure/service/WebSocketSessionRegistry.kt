package org.gobziii.matchservice.infrastructure.service

import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

@Component
class WebSocketSessionRegistry {

    private val sessionToPlayer = ConcurrentHashMap<String, String>()
    private val playerSessions = ConcurrentHashMap<String, MutableSet<String>>()

    fun register(sessionId: String, playerId: String) {
        sessionToPlayer[sessionId] = playerId
        playerSessions.compute(playerId) { _, existing ->
            val sessions = existing ?: ConcurrentHashMap.newKeySet<String>()
            sessions.add(sessionId)
            sessions
        }
    }

    fun unregister(sessionId: String): String? {
        val playerId = sessionToPlayer.remove(sessionId) ?: return null
        playerSessions.computeIfPresent(playerId) { _, sessions ->
            sessions.remove(sessionId)
            if (sessions.isEmpty()) null else sessions
        }
        return playerId
    }

    fun isOnline(playerId: String): Boolean {
        return !playerSessions[playerId].isNullOrEmpty()
    }
}


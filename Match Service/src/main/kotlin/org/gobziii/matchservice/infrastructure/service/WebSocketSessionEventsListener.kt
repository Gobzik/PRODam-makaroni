package org.gobziii.matchservice.infrastructure.service

import org.gobziii.matchservice.application.port.input.MatchUseCase
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.messaging.simp.stomp.StompHeaderAccessor
import org.springframework.stereotype.Component
import org.springframework.web.socket.messaging.SessionConnectEvent
import org.springframework.web.socket.messaging.SessionDisconnectEvent

@Component
class WebSocketSessionEventsListener(
    private val sessionRegistry: WebSocketSessionRegistry,
    private val matchUseCase: MatchUseCase
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    @EventListener
    fun onSessionConnect(event: SessionConnectEvent) {
        val accessor = StompHeaderAccessor.wrap(event.message)
        val sessionId = accessor.sessionId ?: return
        val playerId = accessor.getFirstNativeHeader("X-Player-Id")
            ?: accessor.getFirstNativeHeader("x-player-id")
            ?: return

        if (playerId.isBlank()) {
            return
        }

        sessionRegistry.register(sessionId, playerId)
        matchUseCase.handlePlayerConnected(playerId)
        logger.debug("WebSocket connected: session={}, player={}", sessionId, playerId)
    }

    @EventListener
    fun onSessionDisconnect(event: SessionDisconnectEvent) {
        val sessionId = event.sessionId
        val playerId = sessionRegistry.unregister(sessionId) ?: return

        if (!sessionRegistry.isOnline(playerId)) {
            matchUseCase.handlePlayerDisconnected(playerId)
        }

        logger.debug("WebSocket disconnected: session={}, player={}", sessionId, playerId)
    }
}


package org.gobziii.matchservice.application.service

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class TurnTimeoutScheduler(
    private val matchService: MatchService
) {

    @Scheduled(fixedDelay = 1000)
    fun processExpiredTurns() {
        matchService.processExpiredTurns()
    }

    @Scheduled(fixedDelay = 60000)
    fun processLongWaitingQueuePlayers() {
        matchService.processLongWaitingPlayersForBot()
    }
}


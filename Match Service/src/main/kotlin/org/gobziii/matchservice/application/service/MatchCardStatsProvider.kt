package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.presentation.dto.MoveCardDTO

interface MatchCardStatsProvider {
    fun resolveAll(cardIds: Collection<String>): Map<String, MoveCardDTO>
}


package org.gobziii.matchservice.application.port.output

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchStatus
import java.time.Instant

interface MatchRepository {
    fun save(match: Match): Match
    fun findById(id: String): Match?
    fun findByPlayerId(playerId: String): List<Match>
    fun findByStatus(status: MatchStatus): List<Match>
    fun findActiveMatches(playerId: String): List<Match>
    fun update(match: Match): Match
    fun delete(match: Match)
    fun findMatchesStartedBetween(start: Instant, end: Instant): List<Match>
}
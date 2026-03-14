package org.gobziii.matchservice.infrastructure.persistence.adapter

import org.gobziii.matchservice.application.port.output.MatchRepository
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.infrastructure.persistence.mapper.MatchMapper
import org.gobziii.matchservice.infrastructure.persistence.repository.SpringDataMatchRepository
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class MatchRepositoryAdapter(
    private val repository: SpringDataMatchRepository,
    private val mapper: MatchMapper
) : MatchRepository {

    override fun save(match: Match): Match {
        val entity = mapper.toEntity(match)
        val saved = repository.save(entity)
        return mapper.toDomain(saved)
    }

    override fun findById(id: String): Match? {
        return repository.findById(id)
            .map { mapper.toDomain(it) }
            .orElse(null)
    }

    override fun findByPlayerId(playerId: String): List<Match> {
        return repository.findByPlayer1IdOrPlayer2Id(playerId, playerId)
            .map { mapper.toDomain(it) }
    }

    override fun findByStatus(status: MatchStatus): List<Match> {
        return repository.findByStatus(status)
            .map { mapper.toDomain(it) }
    }

    override fun findActiveMatches(playerId: String): List<Match> {
        return repository.findActiveMatchesByPlayerId(playerId)
            .map { mapper.toDomain(it) }
    }

    override fun update(match: Match): Match {
        val entity = mapper.toEntity(match)
        val updated = repository.save(entity)
        return mapper.toDomain(updated)
    }

    override fun delete(id: String) {
        repository.deleteById(id)
    }

    override fun findMatchesStartedBetween(start: Instant, end: Instant): List<Match> {
        return repository.findMatchesStartedBetween(start, end)
            .map { mapper.toDomain(it) }
    }
}
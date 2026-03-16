package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.PlayerFriendEntity
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerFriendKey
import org.springframework.data.jpa.repository.JpaRepository

interface PlayerFriendJpaRepository : JpaRepository<PlayerFriendEntity, PlayerFriendKey> {
    fun findByPlayerId(playerId: String): List<PlayerFriendEntity>
    fun existsByPlayerIdAndFriendId(playerId: String, friendId: String): Boolean
    fun deleteByPlayerIdAndFriendId(playerId: String, friendId: String): Long
    fun deleteByPlayerIdOrFriendId(playerId: String, friendId: String): Long
}


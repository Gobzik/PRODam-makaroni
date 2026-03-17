package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.FriendRequestEntity
import org.gobziii.serservice.infrastructure.persistence.entity.FriendRequestKey
import org.springframework.data.jpa.repository.JpaRepository

interface FriendRequestJpaRepository : JpaRepository<FriendRequestEntity, FriendRequestKey> {
    fun findByRecipientId(recipientId: String): List<FriendRequestEntity>
    fun existsByRequesterIdAndRecipientId(requesterId: String, recipientId: String): Boolean
    fun deleteByRequesterIdAndRecipientId(requesterId: String, recipientId: String): Long
    fun deleteByRequesterIdOrRecipientId(requesterId: String, recipientId: String): Long
}

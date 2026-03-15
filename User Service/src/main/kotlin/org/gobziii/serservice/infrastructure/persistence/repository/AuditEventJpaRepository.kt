package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.AuditEventEntity
import org.springframework.data.jpa.repository.JpaRepository

interface AuditEventJpaRepository : JpaRepository<AuditEventEntity, String> {
    fun findTop100ByOrderByCreatedAtDesc(): List<AuditEventEntity>
}


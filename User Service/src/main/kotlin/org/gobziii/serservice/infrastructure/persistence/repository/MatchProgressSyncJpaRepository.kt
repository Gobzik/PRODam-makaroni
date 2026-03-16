package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.MatchProgressSyncEntity
import org.springframework.data.jpa.repository.JpaRepository

interface MatchProgressSyncJpaRepository : JpaRepository<MatchProgressSyncEntity, String>


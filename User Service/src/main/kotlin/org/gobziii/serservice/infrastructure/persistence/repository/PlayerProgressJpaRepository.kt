package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.PlayerProgressEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PlayerProgressJpaRepository : JpaRepository<PlayerProgressEntity, String>


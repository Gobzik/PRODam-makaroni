package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.SeasonEntity
import org.springframework.data.jpa.repository.JpaRepository

interface SeasonJpaRepository : JpaRepository<SeasonEntity, String> {
    fun findByIsActiveTrue(): SeasonEntity?
}


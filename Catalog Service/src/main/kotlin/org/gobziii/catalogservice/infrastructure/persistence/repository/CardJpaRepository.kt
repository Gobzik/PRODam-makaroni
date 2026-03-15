package org.gobziii.catalogservice.infrastructure.persistence.repository

import jakarta.persistence.LockModeType
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Lock

interface CardJpaRepository : JpaRepository<CardEntity, String>, JpaSpecificationExecutor<CardEntity> {
    fun findByCode(code: String): CardEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findForUpdateById(id: String): CardEntity?
}


package org.gobziii.catalogservice.infrastructure.persistence.repository

import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query

interface CardJpaRepository : JpaRepository<CardEntity, String>, JpaSpecificationExecutor<CardEntity> {
    @Query("SELECT c FROM CardEntity c WHERE c.id = :id")
    fun findForUpdateById(id: String): CardEntity?
}

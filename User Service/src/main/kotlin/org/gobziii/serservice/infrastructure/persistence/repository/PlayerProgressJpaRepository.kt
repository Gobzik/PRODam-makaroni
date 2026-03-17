package org.gobziii.serservice.infrastructure.persistence.repository

import jakarta.persistence.LockModeType
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerProgressEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface PlayerProgressJpaRepository : JpaRepository<PlayerProgressEntity, String> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from PlayerProgressEntity p where p.userId = :userId")
	fun findForUpdateByUserId(@Param("userId") userId: String): PlayerProgressEntity?
}


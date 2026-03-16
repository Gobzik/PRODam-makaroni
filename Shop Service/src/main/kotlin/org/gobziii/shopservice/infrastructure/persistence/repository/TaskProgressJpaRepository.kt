package org.gobziii.shopservice.infrastructure.persistence.repository

import jakarta.persistence.LockModeType
import org.gobziii.shopservice.infrastructure.persistence.entity.TaskProgressEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface TaskProgressJpaRepository : JpaRepository<TaskProgressEntity, String> {
    fun findAllByUserId(userId: String): List<TaskProgressEntity>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from TaskProgressEntity p where p.userId = :userId and p.taskId = :taskId")
    fun findForUpdate(@Param("userId") userId: String, @Param("taskId") taskId: String): TaskProgressEntity?
}


package org.gobziii.shopservice.infrastructure.persistence.repository

import org.gobziii.shopservice.infrastructure.persistence.entity.TaskClaimEntity
import org.springframework.data.jpa.repository.JpaRepository

interface TaskClaimJpaRepository : JpaRepository<TaskClaimEntity, String>


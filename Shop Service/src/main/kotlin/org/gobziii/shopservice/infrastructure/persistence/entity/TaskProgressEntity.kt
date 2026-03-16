package org.gobziii.shopservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "ecosystem_task_progress")
class TaskProgressEntity(
    @Id
    @Column(length = 128)
    var id: String,
    @Column(name = "user_id", nullable = false, length = 64)
    var userId: String,
    @Column(name = "task_id", nullable = false, length = 64)
    var taskId: String,
    @Column(name = "current_progress", nullable = false)
    var currentProgress: Int = 0,
    @Column(name = "completed_at")
    var completedAt: Instant? = null,
    @Column(name = "claimed_at")
    var claimedAt: Instant? = null,
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = "",
        userId = "",
        taskId = ""
    )

    @PrePersist
    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}


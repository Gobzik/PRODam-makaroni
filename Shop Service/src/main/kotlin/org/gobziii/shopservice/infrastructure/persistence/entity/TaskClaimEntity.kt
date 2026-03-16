package org.gobziii.shopservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "ecosystem_task_claims")
class TaskClaimEntity(
    @Id
    @Column(length = 128)
    var id: String,
    @Column(name = "user_id", nullable = false, length = 64)
    var userId: String,
    @Column(name = "task_id", nullable = false, length = 64)
    var taskId: String,
    @Column(name = "reward_coins", nullable = false)
    var rewardCoins: Int,
    @Column(name = "request_id", length = 128)
    var requestId: String? = null,
    @Column(name = "claimed_at", nullable = false)
    var claimedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = "",
        userId = "",
        taskId = "",
        rewardCoins = 0
    )

    @PrePersist
    fun onCreate() {
        claimedAt = Instant.now()
    }
}


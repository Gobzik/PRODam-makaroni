package org.gobziii.shopservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "ecosystem_tasks")
class EcosystemTaskEntity(
    @Id
    @Column(length = 64)
    var id: String,
    @Column(nullable = false, length = 128)
    var title: String,
    @Column(nullable = false, length = 512)
    var description: String,
    @Column(name = "action_label", nullable = false, length = 128)
    var actionLabel: String,
    @Column(name = "reward_coins", nullable = false)
    var rewardCoins: Int,
    @Column(name = "target_progress", nullable = false)
    var targetProgress: Int,
    @Column(name = "simulation_progress_step", nullable = false)
    var simulationProgressStep: Int,
    @Column(nullable = false)
    var enabled: Boolean = true,
    @Column(name = "display_order", nullable = false)
    var displayOrder: Int = 0,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = "",
        title = "",
        description = "",
        actionLabel = "",
        rewardCoins = 0,
        targetProgress = 1,
        simulationProgressStep = 1
    )

    @PrePersist
    fun onCreate() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}


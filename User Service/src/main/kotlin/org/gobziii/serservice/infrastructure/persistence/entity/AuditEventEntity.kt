package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "audit_events")
class AuditEventEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "actor_id")
    var actorId: String? = null,
    @Column(name = "request_id", nullable = false)
    var requestId: String,
    @Column(name = "event_type", nullable = false)
    var eventType: String,
    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    var payloadJson: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        actorId = null,
        requestId = "",
        eventType = "",
        payloadJson = "{}",
        createdAt = Instant.EPOCH
    )
}


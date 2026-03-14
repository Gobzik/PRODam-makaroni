package org.gobziii.serservice.application.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.serservice.infrastructure.persistence.entity.AuditEventEntity
import org.gobziii.serservice.infrastructure.persistence.repository.AuditEventJpaRepository
import org.gobziii.serservice.presentation.dto.AuditEventResponse
import org.springframework.stereotype.Service

@Service
class AuditService(
    private val auditRepository: AuditEventJpaRepository,
    private val objectMapper: ObjectMapper
) {
    fun write(actorId: String?, requestId: String, eventType: String, payload: Any) {
        auditRepository.save(
            AuditEventEntity(
                actorId = actorId,
                requestId = requestId,
                eventType = eventType,
                payloadJson = objectMapper.writeValueAsString(payload)
            )
        )
    }

    fun latest(): List<AuditEventResponse> {
        return auditRepository.findTop100ByOrderByCreatedAtDesc().map {
            AuditEventResponse(
                id = it.id,
                actorId = it.actorId,
                requestId = it.requestId,
                eventType = it.eventType,
                payloadJson = it.payloadJson,
                createdAt = it.createdAt
            )
        }
    }
}


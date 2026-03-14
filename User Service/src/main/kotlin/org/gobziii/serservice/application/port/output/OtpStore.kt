package org.gobziii.serservice.application.port.output

import org.gobziii.serservice.domain.model.OtpSession

interface OtpStore {
    fun save(session: OtpSession, ttlSeconds: Long)
    fun find(sessionId: String): OtpSession?
    fun delete(sessionId: String)
}


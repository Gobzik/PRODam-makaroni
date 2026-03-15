package org.gobziii.serservice.domain.model

import java.time.Instant

data class OtpSession(
    val sessionId: String,
    val phone: String,
    val otpHash: String,
    val expiresAt: Instant,
    val attemptsLeft: Int
)


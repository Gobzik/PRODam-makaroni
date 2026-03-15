package org.gobziii.serservice.domain.model

import java.time.Instant

data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshTokenExpiresAt: Instant,
    val userId: String
)


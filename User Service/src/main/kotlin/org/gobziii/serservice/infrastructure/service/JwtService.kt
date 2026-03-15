package org.gobziii.serservice.infrastructure.service

import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Date

@Component
class JwtService(
    private val authProperties: AuthProperties
) {
    private val key = Keys.hmacShaKeyFor(authProperties.jwtSecret.toByteArray(StandardCharsets.UTF_8))

    fun issueAccessToken(userId: String, email: String): Pair<String, Instant> {
        val expiresAt = Instant.now().plusSeconds(authProperties.accessTtlSeconds)
        val token = Jwts.builder()
            .subject(userId)
            .claim("email", email)
            .issuedAt(Date())
            .expiration(Date.from(expiresAt))
            .signWith(key)
            .compact()
        return token to expiresAt
    }

    fun parse(token: String): Claims {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload
        } catch (_: Exception) {
            throw UnauthorizedException("Invalid access token")
        }
    }
}


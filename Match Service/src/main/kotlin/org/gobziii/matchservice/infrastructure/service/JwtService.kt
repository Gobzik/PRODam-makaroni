package org.gobziii.matchservice.infrastructure.service

import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.gobziii.matchservice.config.AuthProperties
import org.gobziii.matchservice.domain.exception.UnauthorizedException
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets

@Component
class JwtService(
    authProperties: AuthProperties
) {
    private val key = Keys.hmacShaKeyFor(authProperties.jwtSecret.toByteArray(StandardCharsets.UTF_8))

    fun parse(token: String): Claims {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload
        } catch (_: Exception) {
            throw UnauthorizedException("Invalid access token")
        }
    }
}


package org.gobziii.catalogservice.config

import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets

@Component
class JwtService(private val jwtProperties: JwtProperties) {
    private val key = Keys.hmacShaKeyFor(jwtProperties.secret.toByteArray(StandardCharsets.UTF_8))

    fun parse(token: String): Claims {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload
        } catch (_: Exception) {
            throw IllegalArgumentException("Invalid or expired JWT token")
        }
    }
}


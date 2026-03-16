package org.gobziii.shopservice.config

import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets
import javax.crypto.SecretKey

@Component
class JwtService(
    private val shopProperties: ShopProperties
) {
    private val key: SecretKey by lazy {
        Keys.hmacShaKeyFor(shopProperties.auth.jwtSecret.toByteArray(StandardCharsets.UTF_8))
    }

    fun parse(token: String): Claims {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .payload
    }
}


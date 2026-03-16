package org.gobziii.matchservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "users.auth")
data class AuthProperties(
    val jwtSecret: String
)


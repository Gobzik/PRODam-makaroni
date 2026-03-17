package org.gobziii.serservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "users.auth")
data class AuthProperties(
    val jwtSecret: String,
    val accessTtlSeconds: Long = 900,
    val refreshTtlSeconds: Long = 604800,
    val passwordMinLength: Int = 8,
    val internalAuditToken: String = "local-internal-token",
    val adminToken: String = "local-admin-token"
)


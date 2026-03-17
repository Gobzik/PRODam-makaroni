package org.gobziii.eventsservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "events.auth")
data class AuthProperties(
    val jwtSecret: String,
    val adminToken: String = "local-admin-token"
)


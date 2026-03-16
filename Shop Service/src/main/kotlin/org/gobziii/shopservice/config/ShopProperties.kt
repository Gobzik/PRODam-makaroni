package org.gobziii.shopservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "shop")
data class ShopProperties(
    val auth: Auth = Auth(),
    val catalog: Integration = Integration(),
    val user: UserIntegration = UserIntegration()
) {
    data class Auth(
        val jwtSecret: String = "replace-this-with-at-least-32-characters-secret"
    )

    data class Integration(
        val baseUrl: String = "http://localhost:8083"
    )

    data class UserIntegration(
        val baseUrl: String = "http://localhost:8082"
    )
}


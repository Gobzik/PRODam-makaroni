package org.gobziii.serservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "users.auth")
data class AuthProperties(
    val jwtSecret: String,
    val accessTtlSeconds: Long = 900,
    val refreshTtlSeconds: Long = 604800,
    val otpTtlSeconds: Long = 180,
    val otpAttempts: Int = 5,
    val otpRequestsPerPhonePerHour: Int = 5,
    val otpRequestsPerIpPerHour: Int = 20,
    val returnDebugOtp: Boolean = true,
    val internalAuditToken: String = "change-me"
)


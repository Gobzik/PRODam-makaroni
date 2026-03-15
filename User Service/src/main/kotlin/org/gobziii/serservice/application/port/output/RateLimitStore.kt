package org.gobziii.serservice.application.port.output

interface RateLimitStore {
    fun increment(key: String, windowSeconds: Long): Long
}


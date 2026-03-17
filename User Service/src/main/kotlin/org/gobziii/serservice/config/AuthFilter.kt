package org.gobziii.serservice.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.infrastructure.service.JwtService
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class AuthFilter(
    private val jwtService: JwtService
) : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.requestURI
        val isEconomyInternalEndpoint = path.startsWith("/api/v1/internal/economy")
        return path.startsWith("/api/v1/auth") ||
            (path.startsWith("/api/v1/internal") && !isEconomyInternalEndpoint) ||
            path.startsWith("/api/v1/admin") ||
            path.startsWith("/api/v1/health") ||
            path.startsWith("/actuator") ||
            path.startsWith("/api-docs") ||
            path.startsWith("/v3/api-docs") ||
            path.startsWith("/swagger-ui") ||
            path.startsWith("/swagger-resources")
    }

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, filterChain: FilterChain) {
        try {
            val header = request.getHeader("Authorization") ?: throw UnauthorizedException("Missing Authorization header")
            if (!header.startsWith("Bearer ")) throw UnauthorizedException("Invalid Authorization header")

            val token = header.removePrefix("Bearer ").trim()
            val claims = jwtService.parse(token)
            request.setAttribute("userId", claims.subject)

            filterChain.doFilter(request, response)
        } catch (ex: UnauthorizedException) {
            response.status = HttpServletResponse.SC_UNAUTHORIZED
            response.contentType = "application/json"
            response.writer.write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"${ex.message}\"}")
        }
    }
}


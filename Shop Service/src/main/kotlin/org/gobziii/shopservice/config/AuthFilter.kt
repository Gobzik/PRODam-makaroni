package org.gobziii.shopservice.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class AuthFilter(
    private val jwtService: JwtService,
    private val shopProperties: ShopProperties
) : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.requestURI
        val method = request.method
        val isPublicStorefront = method == "GET" && path == "/api/v1/shop/storefront"
        val hasValidAdminToken = path.startsWith("/api/v1/admin") &&
            request.getHeader("X-Internal-Token") == shopProperties.admin.internalToken
        return isPublicStorefront ||
            hasValidAdminToken ||
            path.startsWith("/api/v1/health") ||
            path.startsWith("/actuator") ||
            path.startsWith("/api-docs") ||
            path.startsWith("/v3/api-docs") ||
            path.startsWith("/swagger-ui") ||
            path.startsWith("/swagger-resources") ||
            method == "OPTIONS"
    }

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, filterChain: FilterChain) {
        try {
            val header = request.getHeader("Authorization")
                ?: return sendUnauthorized(response, "Missing Authorization header")
            if (!header.startsWith("Bearer ")) {
                return sendUnauthorized(response, "Invalid Authorization header format")
            }

            val claims = jwtService.parse(header.removePrefix("Bearer ").trim())
            request.setAttribute("userId", claims.subject)
            filterChain.doFilter(request, response)
        } catch (ex: Exception) {
            sendUnauthorized(response, ex.message ?: "Unauthorized")
        }
    }

    private fun sendUnauthorized(response: HttpServletResponse, message: String) {
        response.status = HttpServletResponse.SC_UNAUTHORIZED
        response.contentType = "application/json"
        response.writer.write("{\"code\":\"UNAUTHORIZED\",\"message\":\"$message\"}")
    }
}


package org.gobziii.catalogservice.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class AuthFilter(private val jwtService: JwtService) : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.servletPath
        val method = request.method

        val isPublicCardsList = method == "GET" && path == "/api/v1/cards"
        val isPublicCardById = method == "GET" && path.startsWith("/api/v1/cards/")
        val isHealthEndpoint = path.startsWith("/api/v1/health")
        val isDocumentationEndpoint =
            path.startsWith("/actuator") ||
                path.startsWith("/v3/api-docs") ||
                path.startsWith("/swagger-ui") ||
                path.startsWith("/swagger-resources")
        val isCorsPreflight = method == "OPTIONS"

        return isPublicCardsList || isPublicCardById || isHealthEndpoint || isDocumentationEndpoint || isCorsPreflight
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        try {
            val header = request.getHeader("Authorization")
                ?: return sendUnauthorized(response, "Missing Authorization header")
            if (!header.startsWith("Bearer "))
                return sendUnauthorized(response, "Invalid Authorization header format")

            val token = header.removePrefix("Bearer ").trim()
            val claims = jwtService.parse(token)
            request.setAttribute("userId", claims.subject)
            filterChain.doFilter(request, response)
        } catch (ex: Exception) {
            sendUnauthorized(response, ex.message ?: "Unauthorized")
        }
    }

    private fun sendUnauthorized(response: HttpServletResponse, message: String) {
        response.status = HttpServletResponse.SC_UNAUTHORIZED
        response.contentType = "application/json"
        response.writer.write("""{"code":"UNAUTHORIZED","message":"$message"}""")
    }
}


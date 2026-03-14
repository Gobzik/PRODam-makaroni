package org.gobziii.serservice.presentation.exception

import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.TooManyRequestsException
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.domain.exception.ValidationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException::class, MethodArgumentNotValidException::class)
    fun handleValidation(ex: Exception): ResponseEntity<Map<String, Any>> = error(HttpStatus.BAD_REQUEST, ex.message ?: "Validation error")

    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(ex: UnauthorizedException): ResponseEntity<Map<String, Any>> = error(HttpStatus.UNAUTHORIZED, ex.message ?: "Unauthorized")

    @ExceptionHandler(ForbiddenException::class)
    fun handleForbidden(ex: ForbiddenException): ResponseEntity<Map<String, Any>> = error(HttpStatus.FORBIDDEN, ex.message ?: "Forbidden")

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException): ResponseEntity<Map<String, Any>> = error(HttpStatus.NOT_FOUND, ex.message ?: "Not found")

    @ExceptionHandler(TooManyRequestsException::class)
    fun handleTooMany(ex: TooManyRequestsException): ResponseEntity<Map<String, Any>> = error(HttpStatus.TOO_MANY_REQUESTS, ex.message ?: "Too many requests")

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<Map<String, Any>> = error(HttpStatus.INTERNAL_SERVER_ERROR, ex.message ?: "Internal error")

    private fun error(status: HttpStatus, message: String): ResponseEntity<Map<String, Any>> {
        return ResponseEntity.status(status).body(
            mapOf(
                "status" to status.value(),
                "error" to status.reasonPhrase,
                "message" to message,
                "timestamp" to Instant.now()
            )
        )
    }
}


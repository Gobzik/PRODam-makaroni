package org.gobziii.serservice.presentation.exception

import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.domain.exception.ConflictException
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.TooManyRequestsException
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.domain.exception.CatalogUnavailableException
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.slf4j.LoggerFactory
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {
    private val logger = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(ValidationException::class)
    fun handleValidation(ex: ValidationException): ResponseEntity<ErrorResponse> = error(HttpStatus.BAD_REQUEST, ex.message ?: "Validation error")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleBeanValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val message = ex.bindingResult.fieldErrors.firstOrNull()?.defaultMessage ?: "Validation error"
        return error(HttpStatus.BAD_REQUEST, message)
    }

    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(ex: UnauthorizedException): ResponseEntity<ErrorResponse> = error(HttpStatus.UNAUTHORIZED, ex.message ?: "Unauthorized")

    @ExceptionHandler(ForbiddenException::class)
    fun handleForbidden(ex: ForbiddenException): ResponseEntity<ErrorResponse> = error(HttpStatus.FORBIDDEN, ex.message ?: "Forbidden")

    @ExceptionHandler(ConflictException::class)
    fun handleConflict(ex: ConflictException): ResponseEntity<ErrorResponse> = error(HttpStatus.CONFLICT, ex.message ?: "Conflict")

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException): ResponseEntity<ErrorResponse> = error(HttpStatus.NOT_FOUND, ex.message ?: "Not found")

    @ExceptionHandler(TooManyRequestsException::class)
    fun handleTooMany(ex: TooManyRequestsException): ResponseEntity<ErrorResponse> = error(HttpStatus.TOO_MANY_REQUESTS, ex.message ?: "Too many requests")

    @ExceptionHandler(CatalogUnavailableException::class)
    fun handleCatalogUnavailable(ex: CatalogUnavailableException): ResponseEntity<ErrorResponse> =
        error(HttpStatus.SERVICE_UNAVAILABLE, ex.message ?: "Catalog service is unavailable")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(ex: DataIntegrityViolationException): ResponseEntity<ErrorResponse> {
        val rawMessage = ex.mostSpecificCause?.message ?: ex.message.orEmpty()
        logger.warn("Data integrity violation: {}", rawMessage)

        val message = when {
            rawMessage.contains("phone_e164", ignoreCase = true) ->
                "Database schema is outdated: users.phone_e164 is still NOT NULL. Apply latest Flyway migrations."
            rawMessage.contains("uq_users_email_ci", ignoreCase = true) ||
                rawMessage.contains("users_email_key", ignoreCase = true) ||
                (rawMessage.contains("email", ignoreCase = true) && rawMessage.contains("duplicate", ignoreCase = true)) ->
                "Email is already registered"
            rawMessage.contains("uq_users_display_name_ci", ignoreCase = true) ||
                (rawMessage.contains("display_name", ignoreCase = true) && rawMessage.contains("duplicate", ignoreCase = true)) ->
                "Display name is already taken"
            else -> "Request violates data constraints"
        }
        return error(HttpStatus.BAD_REQUEST, message)
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<ErrorResponse> = error(HttpStatus.INTERNAL_SERVER_ERROR, ex.message ?: "Internal error")

    private fun error(status: HttpStatus, message: String): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(status)
            .body(
                ErrorResponse(
                    status = status.value(),
                    error = status.reasonPhrase,
                    message = message,
                    timestamp = Instant.now()
                )
            )
    }
}


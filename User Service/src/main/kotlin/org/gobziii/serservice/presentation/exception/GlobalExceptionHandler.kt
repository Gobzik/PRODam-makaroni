package org.gobziii.serservice.presentation.exception

import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.TooManyRequestsException
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {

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

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException): ResponseEntity<ErrorResponse> = error(HttpStatus.NOT_FOUND, ex.message ?: "Not found")

    @ExceptionHandler(TooManyRequestsException::class)
    fun handleTooMany(ex: TooManyRequestsException): ResponseEntity<ErrorResponse> = error(HttpStatus.TOO_MANY_REQUESTS, ex.message ?: "Too many requests")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(ex: DataIntegrityViolationException): ResponseEntity<ErrorResponse> {
        val message = "Request violates data constraints"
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


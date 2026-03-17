package org.gobziii.shopservice.presentation.exception

import org.gobziii.shopservice.domain.exception.CatalogUnavailableException
import org.gobziii.shopservice.domain.exception.ConflictException
import org.gobziii.shopservice.domain.exception.NotFoundException
import org.gobziii.shopservice.domain.exception.ShopServiceException
import org.gobziii.shopservice.domain.exception.UnauthorizedException
import org.gobziii.shopservice.domain.exception.UserEconomyUnavailableException
import org.gobziii.shopservice.domain.exception.ValidationException
import org.gobziii.shopservice.presentation.dto.ErrorResponse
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

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException): ResponseEntity<ErrorResponse> = error(HttpStatus.NOT_FOUND, ex.message ?: "Not found")

    @ExceptionHandler(ConflictException::class)
    fun handleConflict(ex: ConflictException): ResponseEntity<ErrorResponse> = error(HttpStatus.CONFLICT, ex.message ?: "Conflict")

    @ExceptionHandler(CatalogUnavailableException::class, UserEconomyUnavailableException::class)
    fun handleDependencyError(ex: ShopServiceException): ResponseEntity<ErrorResponse> =
        error(HttpStatus.SERVICE_UNAVAILABLE, ex.message ?: "Dependency is unavailable")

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


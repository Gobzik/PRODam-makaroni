package org.gobziii.matchservice.presentation.exception

import org.gobziii.matchservice.domain.exception.*
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.servlet.resource.NoResourceFoundException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(MatchNotFoundException::class)
    fun handleMatchNotFound(ex: MatchNotFoundException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse(ex.message, "MATCH_NOT_FOUND"))
    }

    @ExceptionHandler(MatchAlreadyStartedException::class)
    fun handleMatchAlreadyStarted(ex: MatchAlreadyStartedException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(ErrorResponse(ex.message, "MATCH_ALREADY_STARTED"))
    }

    @ExceptionHandler(MatchFullException::class)
    fun handleMatchFull(ex: MatchFullException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(ErrorResponse(ex.message, "MATCH_FULL"))
    }

    @ExceptionHandler(InvalidMoveException::class)
    fun handleInvalidMove(ex: InvalidMoveException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse(ex.message, "INVALID_MOVE"))
    }

    @ExceptionHandler(NotYourTurnException::class)
    fun handleNotYourTurn(ex: NotYourTurnException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse(ex.message, "NOT_YOUR_TURN"))
    }

    @ExceptionHandler(InvalidPlayerException::class)
    fun handleInvalidPlayer(ex: InvalidPlayerException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse(ex.message, "INVALID_PLAYER"))
    }

    @ExceptionHandler(MatchmakingException::class)
    fun handleMatchmaking(ex: MatchmakingException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse(ex.message, "MATCHMAKING_ERROR"))
    }

    @ExceptionHandler(MatchOperationException::class)
    fun handleMatchOperation(ex: MatchOperationException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse(ex.message, "MATCH_OPERATION_ERROR"))
    }

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResource(ex: NoResourceFoundException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse(ex.message, "NOT_FOUND"))
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<ErrorResponse> {
        log.error("Unhandled exception", ex)
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("Internal server error", "INTERNAL_ERROR"))
    }
}

data class ErrorResponse(
    val message: String?,
    val code: String,
    val timestamp: Instant = Instant.now()
)
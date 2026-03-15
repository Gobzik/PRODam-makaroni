package org.gobziii.matchservice.domain.exception

sealed class MatchException(message: String) : RuntimeException(message)

class MatchNotFoundException(id: String) : MatchException("Match not found: $id")

class MatchAlreadyStartedException(id: String) : MatchException("Match already started: $id")

class MatchFullException(id: String) : MatchException("Match is full: $id")

class InvalidMoveException(message: String) : MatchException(message)

class NotYourTurnException(playerId: String) : MatchException("Not your turn: $playerId")

class InvalidPlayerException(message: String) : MatchException(message)

class MatchmakingException(message: String) : MatchException(message)

// Generic operation exception for match-related invalid operations (e.g. canceling a finished match)
class MatchOperationException(message: String) : MatchException(message)

class UnauthorizedException(message: String) : MatchException(message)


package org.gobziii.serservice.domain.exception

open class UsersServiceException(message: String) : RuntimeException(message)

class UnauthorizedException(message: String) : UsersServiceException(message)
class ForbiddenException(message: String) : UsersServiceException(message)
class ConflictException(message: String) : UsersServiceException(message)
class ValidationException(message: String) : UsersServiceException(message)
class NotFoundException(message: String) : UsersServiceException(message)
class TooManyRequestsException(message: String) : UsersServiceException(message)
class CatalogUnavailableException(message: String) : UsersServiceException(message)


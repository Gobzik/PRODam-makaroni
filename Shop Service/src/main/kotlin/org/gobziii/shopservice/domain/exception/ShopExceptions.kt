package org.gobziii.shopservice.domain.exception

open class ShopServiceException(message: String) : RuntimeException(message)

class UnauthorizedException(message: String) : ShopServiceException(message)
class ValidationException(message: String) : ShopServiceException(message)
class NotFoundException(message: String) : ShopServiceException(message)
class ConflictException(message: String) : ShopServiceException(message)
class CatalogUnavailableException(message: String) : ShopServiceException(message)
class UserEconomyUnavailableException(message: String) : ShopServiceException(message)


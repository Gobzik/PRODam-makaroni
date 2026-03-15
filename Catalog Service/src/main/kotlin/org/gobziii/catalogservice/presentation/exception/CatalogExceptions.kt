package org.gobziii.catalogservice.presentation.exception

class NotFoundException(message: String) : RuntimeException(message)
class ForbiddenException(message: String) : RuntimeException(message)


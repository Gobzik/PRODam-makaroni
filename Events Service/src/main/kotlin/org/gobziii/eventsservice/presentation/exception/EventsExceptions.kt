package org.gobziii.eventsservice.presentation.exception

open class EventsServiceException(message: String) : RuntimeException(message)
class NotFoundException(message: String) : EventsServiceException(message)
class ValidationException(message: String) : EventsServiceException(message)
class ForbiddenException(message: String) : EventsServiceException(message)


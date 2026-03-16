# Валидация полей: email, пароль, ник

Документ описывает, какие проверки реально применяются на backend сейчас (User Service), где именно они находятся и какие ошибки получает клиент.

## 1) Email

### Где валидируется

- DTO в `User Service/src/main/kotlin/org/gobziii/serservice/presentation/dto/AuthDto.kt`:
  - `@NotBlank`
  - `@Email`
  - `@Size(max = 255)`
- Нормализация и доп. проверка в `User Service/src/main/kotlin/org/gobziii/serservice/application/service/EmailNormalizer.kt`:
  - `trim()`
  - `lowercase()`
  - regex: `^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`
- Проверка уникальности в `User Service/src/main/kotlin/org/gobziii/serservice/application/service/AuthService.kt`:
  - `existsByEmailIgnoreCase(...)`
- Защита на уровне БД:
  - `users.email` уникален (`UserEntity` + unique index)

### Что вернется клиенту при ошибке

- Невалидный формат/пусто -> `400 Bad Request`
- Email уже занят -> `400 Bad Request`, сообщение `Email is already registered`

## 2) Пароль

### Где валидируется

- DTO в `User Service/src/main/kotlin/org/gobziii/serservice/presentation/dto/AuthDto.kt`:
  - `@NotBlank`
  - `@Size(min = 8, max = 72)`
- Бизнес-валидация в `User Service/src/main/kotlin/org/gobziii/serservice/application/service/AuthService.kt` (`validatePassword`):
  - длина не меньше `auth.passwordMinLength` (по конфигу)
  - должен содержать хотя бы одну букву
  - должен содержать хотя бы одну цифру

### Что вернется клиенту при ошибке

- Слабый пароль -> `400 Bad Request`, например:
  - `Password must be at least <N> characters`
  - `Password must contain letters and digits`

## 3) Ник (displayName / username)

Важно: в проекте есть два разных пользовательских поля.

- `displayName` - имя текущего игрока (профиль/регистрация).
- `username` в social API - строка для поиска друга (`AddFriendRequest.username`), сравнивается с `displayName` другого пользователя.

### 3.1 displayName

#### Где валидируется

- Регистрация (`RegisterRequest.displayName`) в `AuthDto.kt`:
  - опционально
  - `@Size(min = 2, max = 32)` если поле передано
- Обновление профиля (`UpdateProfileRequest.displayName`) в `UserDto.kt`:
  - опционально
  - `@Size(min = 2, max = 32)` если поле передано
- Нормализация при регистрации в `AuthService.kt`:
  - `trim()`
  - если после trim пусто -> считается не заданным, подставляется значение по умолчанию из email

#### Особенность

- В `PATCH /profile/me` trim не применяется в сервисе отдельно: валидируется длина как пришла в запросе.

### 3.2 username для добавления в друзья

#### Где валидируется

- `AddFriendRequest.username` в `UserDto.kt`:
  - `@NotBlank`
  - `@Size(max = 64)`
- Поиск игрока в `UserService.addFriend(...)`:
  - `findFirstByDisplayNameIgnoreCase(username)`

#### Что вернется клиенту при ошибке

- Не найден пользователь с таким именем -> `404 Not Found`, `Friend not found`
- Попытка добавить самого себя -> `400 Bad Request`, `Cannot add yourself as friend`

## 4) Общий формат ошибок валидации

- Глобальный обработчик: `User Service/src/main/kotlin/org/gobziii/serservice/presentation/exception/GlobalExceptionHandler.kt`
- Bean Validation (`@NotBlank`, `@Size`, `@Email`) -> `400`, в `message` обычно первая ошибка по полю.
- Domain Validation (`ValidationException`) -> `400`, `message` из сервиса.

## 5) Короткий чек-лист для мобильного клиента

- Перед отправкой формы регистрации проверять локально:
  - email не пустой и похож на email
  - пароль минимум 8 символов, содержит букву и цифру
  - displayName (если заполнен) длиной 2..32
- Для друзей:
  - username не пустой и до 64 символов
- На `400` всегда показывать `message` от backend пользователю.


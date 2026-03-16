# Реализованные модификации в Shop Service

Ниже перечислены все операции `Shop Service`, которые **изменяют состояние системы**.

## 1. Создать или обновить бустер
- **Endpoint:** `POST /api/v1/admin/shop/boosters`
- **Кто вызывает:** администратор с Bearer JWT
- **Что делает:**
  - если `id` **не передан**, создает новый бустер и автоматически генерирует `UUID`;
  - если `id` **передан**, обновляет существующий бустер с этим `id`;
  - если `id` передан, но бустер не найден — возвращает ошибку `404`.
- **Какие поля можно менять:**
  - `name`
  - `description`
  - `priceCoins`
  - `cardsPerPack`
  - `guaranteedCards`
  - `enabled`
  - `displayOrder`
- **Бизнес-ограничения:**
  - `guaranteedCards <= cardsPerPack`

## 2. Полностью заменить дроп-пул бустера
- **Endpoint:** `PUT /api/v1/admin/shop/boosters/{boosterId}/drop-pool`
- **Кто вызывает:** администратор с Bearer JWT
- **Что делает:**
  - полностью удаляет старый пул выпадения для бустера;
  - записывает новый список карточек и весов выпадения.
- **Какие поля можно менять у записи дроп-пула:**
  - `cardId`
  - `poolType` (`STANDARD` / `GUARANTEED`)
  - `weight`
  - `enabled`
- **Бизнес-ограничения:**
  - все `cardId` должны существовать в `Catalog Service`;
  - если в бустере есть обычные карты (`cardsPerPack > guaranteedCards`), `STANDARD` пул не может быть пустым;
  - если `guaranteedCards > 0`, `GUARANTEED` пул не может быть пустым.

## 3. Создать или обновить задание экосистемы
- **Endpoint:** `POST /api/v1/admin/ecosystem/tasks`
- **Кто вызывает:** администратор с Bearer JWT
- **Что делает:**
  - если `id` **не передан**, создает новое задание и автоматически генерирует `UUID`;
  - если `id` **передан**, обновляет существующее задание с этим `id`;
  - если `id` передан, но задание не найдено — возвращает ошибку `404`.
- **Какие поля можно менять:**
  - `title`
  - `description`
  - `actionLabel`
  - `rewardCoins`
  - `targetProgress`
  - `simulationProgressStep`
  - `enabled`
  - `displayOrder`
- **Бизнес-ограничения:**
  - `simulationProgressStep <= targetProgress`

## 4. Купить бустер
- **Endpoint:** `POST /api/v1/shop/boosters/{boosterId}/purchase`
- **Кто вызывает:** авторизованный пользователь
- **Что делает:**
  - проверяет доступность бустера;
  - выполняет детерминированный ролл карт;
  - списывает монеты через `User Service`;
  - начисляет карты пользователю;
  - сохраняет факт покупки.
- **Особенности:**
  - поддерживается идемпотентность через `X-Request-Id`.

## 5. Симулировать выполнение задания
- **Endpoint:** `POST /api/v1/ecosystem/tasks/{taskId}/simulate`
- **Кто вызывает:** авторизованный пользователь
- **Что делает:**
  - увеличивает прогресс по заданию на `simulationProgressStep`;
  - при достижении `targetProgress` помечает задание как выполненное.
- **Особенности:**
  - прогресс не увеличивается после `claim`;
  - прогресс не превышает `targetProgress`.

## 6. Получить награду за задание
- **Endpoint:** `POST /api/v1/ecosystem/tasks/{taskId}/claim`
- **Кто вызывает:** авторизованный пользователь
- **Что делает:**
  - проверяет, что задание выполнено;
  - начисляет `rewardCoins` через `User Service`;
  - сохраняет факт получения награды.
- **Особенности:**
  - поддерживается идемпотентность;
  - повторный `claim` не должен начислять награду второй раз.

## Что НЕ является модификацией
Следующие endpoints только читают данные и ничего не изменяют:
- `GET /api/v1/shop/storefront`
- `GET /api/v1/admin/shop/boosters`
- `GET /api/v1/admin/shop/boosters/{boosterId}/drop-pool`
- `GET /api/v1/admin/ecosystem/tasks`
- `GET /api/v1/ecosystem/tasks`


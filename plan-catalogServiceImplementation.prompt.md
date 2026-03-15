## Plan: MVP Catalog Service (read + patch)

Сфокусировать внедрение `Catalog Service` на MVP из операций чтения и патчей баланса, с `PostgreSQL` как source of truth и `Redis` как кэшем чтения. Все правила редкостей, баланса и синергий централизовать в каталоге, а `User Service` и `Match Service` перевести на потребление готовых каталоговых данных, чтобы убрать дубли правил и снизить рассинхрон между сервисами.

### Steps
1. Зафиксировать новые границы ответственности в [MICROSERVICES.md](MICROSERVICES.md) и [TZ.md](TZ.md) через `Catalog Service`-first правила.
2. Уточнить MVP-контракт API в [api-docs.json](api-docs.json): `GET /cards`, `GET /cards/{id}`, `PATCH /admin/cards/{id}`.
3. Спроектировать хранение в [Catalog Service/src/main/resources](Catalog%20Service/src/main/resources/) для `cards`, `card_versions`, `balance_patches` и cache-ключей `card:*`.
4. Вынести доменные правила в [Catalog Service/src/main/kotlin/org/gobziii/catalogservice](Catalog%20Service/src/main/kotlin/org/gobziii/catalogservice/) через `RarityRules`, `BalanceRules`, `SynergyRules`.
5. Спланировать потребление каталога в [Match Service/src/main/kotlin](Match%20Service/src/main/kotlin/) и [User Service/src/main/kotlin](User%20Service/src/main/kotlin/) через `CatalogClient` без локальных правил.

### Further Considerations
1. Как применять `PATCH`: мгновенно в матчах или с версионированием патча до нового матча?
2. Стратегия Redis-инвалидации: `write-through`, `cache-aside` или versioned keys по `card_version`?
3. Нужен ли отдельный read-model для синергий: хранить вычисления заранее или считать на чтении?

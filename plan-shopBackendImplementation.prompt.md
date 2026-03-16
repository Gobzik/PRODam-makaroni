## Plan: Backend магазина и бустеров

Черновик плана: превратить почти пустой `Shop Service` в отдельный backend для витрины магазина, покупки бустеров, симуляции экосистемных заданий и admin-настройки ассортимента. Экономику пользователя лучше не дублировать: `User Service` уже хранит `PlayerProgressEntity` и `CardOwnershipEntity`, а `Catalog Service` уже является источником карточных метаданных через `CatalogController`.

### Steps
1. Зафиксировать границы `Shop Service` в [MICROSERVICES.md](MICROSERVICES.md), [C4_CONTAINER_LEVEL2.md](C4_CONTAINER_LEVEL2.md) и [docker-compose.yml](docker-compose.yml), опираясь на `ShopServiceApplication`, `PlayerProgressEntity`, `CatalogController`.
2. Спроектировать доменную модель магазина вокруг [Shop Service/src/main/resources/application.yaml](Shop%20Service/src/main/resources/application.yaml): бустеры, витрина, дроп-пулы, покупки, задания, клеймы, аудит.
3. Определить публичный и admin API рядом с [Shop Service/src/main/kotlin/org/gobziii/shopservice/ShopServiceApplication.kt](Shop%20Service/src/main/kotlin/org/gobziii/shopservice/ShopServiceApplication.kt), по образцу `CatalogController`, `AuthFilter`, `OpenApiConfig`.
4. Спланировать межсервисные контракты с [User Service/src/main/kotlin/org/gobziii/serservice/application/service/UserService.kt](User%20Service/src/main/kotlin/org/gobziii/serservice/application/service/UserService.kt) и [User Service/src/main/kotlin/org/gobziii/serservice/infrastructure/service/CatalogClient.kt](User%20Service/src/main/kotlin/org/gobziii/serservice/infrastructure/service/CatalogClient.kt) для списания монет, выдачи карт и обогащения витрины.
5. Развести бизнес-потоки покупки бустера и симуляции заданий с учетом `ProgressResponse`, `GlobalExceptionHandler` и идемпотентности claim-операций без “потери выполнения”.
6. Подготовить инфраструктурный каркас в [Shop Service/build.gradle](Shop%20Service/build.gradle) и [docker-compose.yml](docker-compose.yml): web/JPA/validation/Flyway/OpenAPI, `shop-postgres`, конфиги base-url и internal token.

### Further Considerations
1. Где хранить валюту и инвентарь? A: в `User Service` — рекомендую; B: копировать в Shop; C: выносить позже в отдельный Reward/Economy Service.
А
2. Как моделировать выпадение бустера? A: веса на карту; B: слоты по редкости; C: гибрид с гарантированным редким слотом — рекомендую.
С
3. Это черновик для ревью: после ваших комментариев можно сузить план до конкретных endpoint-ов, таблиц и DTO.

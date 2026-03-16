# Match modifiers: текущий статус реализации

Этот файл фиксирует **фактически реализованные** модификаторы в `Match Service`.

## Реализовано

| Модификатор | Статус | Где реализовано |
|---|---|---|
| `PLUS` | Реализован | `MatchService.applyCaptures` (шаг правила PLUS) |
| `COMBO` | Реализован | `MatchService.applyCaptures` (цепные захваты после переворотов) |
| `ELEMENTAL` | Реализован | `MatchService.applyElemental` + `MatchModifiersService.generateBoardElements` |

## Доступны в валидации, но без игровой логики

Следующие модификаторы принимаются и валидируются, но отдельной механики эффекта в логике матча сейчас нет:

- `OPEN`
- `SUDDEN_DEATH`
- `REVERSE`
- `SAME`

Источник списка допустимых значений: `MatchModifiersService.VALID_MODIFIERS`.

## Примечание по запуску матча без modifiers

Если `modifiers` не переданы (`null`), матч стартует в обычном режиме: `[]` (без модификаторов).


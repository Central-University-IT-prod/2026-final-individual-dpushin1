# Пакет тестовых данных и сценариев демо

Этот документ описывает набор данных и пошаговые сценарии для демонстрации работы платформы LOTTY A/B.

## 1. Предусловия и Тестовые данные

### 1.1 Пользователи (In-Memory Auth)

Для доступа к админским функциям используйте Basic Auth.

| Username     | Password | Роль         | Описание                                  |
|--------------|----------|--------------|-------------------------------------------|
| `admin`      | `1`      | ADMIN        | Полный доступ                             |
| `experimenter`| `1`     | EXPERIMENTER | Создание и управление экспериментами      |
| `approver`   | `1`      | APPROVER     | Только согласование (approve/reject)      |
| `viewer`     | `1`      | VIEWER       | Только чтение                             |

### 1.2 Сущности (Entities)

Для клиентских вызовов (`Decide`, `Event`) аутентификация не требуется.
Используйте произвольные `entityId` для симуляции пользователей:
- `user-001` (Попадет в Variant A)
- `user-002` (Попадет в Variant B)
- `user-guardrail` (Для проверки сброса эксперимента)

### 1.3 Feature Flags

Сценарии строятся на базе флага `demo-button-color`.

**Создание флага:**
```bash
curl -u   -X POST http://localhost:80/api/admin/feature-flags \
  -H "Content-Type: application/json" \
  -d '{
    "key": "demo-button-color",
    "defaultValue": "blue",
    "type": "STRING",
    "description": "Цвет кнопки покупки"
  }'
```

---

## 2. Сценарий 1: Happy Path (Полный цикл эксперимента)

**Цель:** Продемонстрировать создание, согласование, запуск эксперимента, получение решения и отправку события.

### Шаг 1: Проверка дефолтного значения (до эксперимента)
**Запрос:**
```bash
curl -X POST http://localhost:80/api/decide \
  -H "Content-Type: application/json" \
  -d '{
    "flagKeys": ["demo-button-color"],
    "entityId": "user-001"
  }'
```
**Ожидаемый результат:** `value: "blue"`, `reason: "DEFAULT_HANDLING"`

### Шаг 2: Создание черновика эксперимента (Draft)
Пользователь `experimenter` создает эксперимент `EXP-001`.
**Запрос:**
```bash
curl -u   -X POST http://localhost:80/api/admin/experiments \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Тест красной кнопки",
    "flagKey": "demo-button-color",
    "audiencePercent": 100,
    "minApprovals": 1,
    "targetMetricKey": "conversion_rate",
    "variants": [
      { "name": "Control", "value": "blue", "weight": 50, "isControl": true },
      { "name": "Treatment", "value": "red", "weight": 50, "isControl": false }
    ]
  }'
```
**Сохраните `id` созданного эксперимента из ответа.**

### Шаг 3: Отправка на ревью
**Запрос:**
```bash
curl -u   -X POST http://localhost:80/api/admin/experiments/{YOUR_EXP_ID}/review
```
**Ожидаемый статус:** `IN_REVIEW`

### Шаг 4: Апрув (Approve)
Пользователь `approver` одобряет эксперимент.
**Запрос:**
```bash
curl -u   -X POST http://localhost:80/api/admin/experiments/{YOUR_EXP_ID}/approve
```
**Ожидаемый статус:** `APPROVED`

### Шаг 5: Запуск (Start)
**Запрос:**
```bash
curl -u   -X POST http://localhost:80/api/admin/experiments/{YOUR_EXP_ID}/start
```
**Ожидаемый статус:** `RUNNING`

### Шаг 6: Получение варианта (Decide)
Проверяем распределение.
**Запрос (User 1 - Control?):**
```bash
curl -X POST http://localhost:80/api/decide \
  -H "Content-Type: application/json" \
  -d '{ "flagKeys": ["demo-button-color"], "entityId": "user-001" }'
```
**Запрос (User 2 - Treatment?):**
```bash
curl -X POST http://localhost:80/api/decide \
  -H "Content-Type: application/json" \
  -d '{ "flagKeys": ["demo-button-color"], "entityId": "user-002" }'
```
**Ожидаемый результат:** Разные значения (`blue`/`red`) или одно, в зависимости от хеша, но с `decisionId`.

### Шаг 7: Отправка события (Conversion)
Используйте `decisionId` из предыдущего шага.
**Запрос:**
```bash
curl -X POST http://localhost:80/api/events \
  -H "Content-Type: application/json" \
  -d '{
    "decisionId": "{DECISION_ID_FROM_STEP_6}",
    "type": "conversion",
    "properties": { "amount": 100 }
  }'
```
**Ожидаемый результат:** `200 OK`

---

## 3. Сценарий 2: Edge Cases и Ошибки

### 3.1 Попытка запуска без апрува
**Действие:** Создать черновик и сразу попытаться сделать `/start`.
**Ожидаемый результат:** `400 Bad Request` или `409 Conflict`. Сообщение: "Нельзя запустить DRAFT".

### 3.2 Self-Approve Protection
**Действие:** Создатель эксперимента (`experimenter`) пытается сделать `/approve` своему эксперименту.
**Ожидаемый результат:** `400 Bad Request`. Сообщение: "Создатель не может апрувить".

### 3.3 Конфликт экспериментов
**Действие:** Попытаться запустить второй эксперимент для флага `demo-button-color`, когда первый уже `RUNNING`.
**Ожидаемый результат:** `409 Conflict`. Сообщение: "Уже есть активный эксперимент".

---

## 4. Сценарий: Guardrails (Автоматическая остановка)

*Если реализован воркер проверки метрик*

1. Создать эксперимент с Guardrail на метрику `errors`.
2. Запустить эксперимент.
3. Отправить серию событий `error` для пользователей в экспериментальной группе.
4. Подождать цикл пересчета (или дернуть ручку пересчета, если есть).
5. Проверить статус эксперимента -> `PAUSED`?



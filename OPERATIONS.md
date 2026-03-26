# Наблюдаемость и Операционная готовность (Operations)

## 1. Health Checks (Проверки здоровья)

Сервис предоставляет стандартные эндпоинты для Kubernetes/Docker.

- **Liveness Probe:** `GET /actuator/health/liveness` или `GET /health`
  - Возвращает `200 OK`, если приложение запущено.
- **Readiness Probe:** `GET /actuator/health/readiness` или `GET /ready`
  - Возвращает `200 OK`, когда БД подключена и миграции прошли.

## 2. Логирование

Логи пишутся в стандартный вывод (STDOUT) в формате JSON для удобного сбора (ELK/Splunk).
Такой вариант выбран неслучайно, best practice будет использовать 'docker logs'.
Формат настроен через `logback-spring.xml` + `logstash-logback-encoder`.

**Пример лога:**
```json
{
  "timestamp": "2026-02-24T12:00:00.000Z",
  "level": "INFO",
  "thread": "http-nio-80-exec-1",
  "logger": "com.lotty.service.DecideService",
  "message": "User user-123 assigned to variant Treatment in experiment EXP-001",
  "context": "default"
}
```

## 3. Метрики (Prometheus)

Эндпоинт: `GET /actuator/prometheus`

**Ключевые метрики:**

| Имя метрики | Тип | Описание |
|---|---|---|
| `decide_requests_total` | Counter | Общее количество запросов на выдачу вариантов |
| `events_received_total` | Counter | Количество принятых событий аналитики |
| `experiment_creation_count` | Counter | Количество созданных экспериментов |
| `http_server_requests_seconds` | Summary | Время отклика HTTP эндпоинтов |
| `jvm_memory_used_bytes` | Gauge | Использование памяти JVM |

## 4. Эксплуатация

### Линтинг и Форматирование
Проект использует **Spotless** для Java.

- **Запустить все проверки кода и тесты:** `./gradlew check`
- **Проверить линтером (Checkstyle):** `./gradlew checkstyleMain`
- **Автоматически отформатировать код (Spotless):** `./gradlew spotlessApply`
- **Проверить форматирование без изменений:** `./gradlew spotlessCheck`

### Обработка роста данных
- Используются индексы в БД на полях поиска (`flag_key`, `status` и т.д.).
- Логирование асинхронное (через Logback AsyncAppender по умолчанию в Spring Boot, если настроено).


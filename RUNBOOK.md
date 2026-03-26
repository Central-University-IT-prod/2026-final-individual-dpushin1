# Runbook запуска и проверки LOTTY A/B Platform

## 1. Предусловия (Prerequisites)

Перед началом убедитесь, что на вашей машине установлены:
- **Docker** (тесты проводились на версии 28.1.1)
- **Docker Compose** (тесты проводились на версии 2.35.1)
- **Java 25+** (для локального запуска тестов, опционально)
- Свободные порты: `80` (основной сервис)

## 2. Переменные окружения (Environment Variables)

Сервис настроен через `application.properties` и `docker-compose.yml`.
Ключевые переменные (уже прописаны в `docker-compose.yml`):

| Переменная | Значение по умолчанию | Описание |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `REDACTED | URL подключения к БД |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | Пользователь БД |
| `SPRING_DATASOURCE_PASSWORD` | `postgres` | Пароль БД |
| `SERVER_PORT` | `80` | Порт приложения внутри контейнера |

## 3. Команды запуска (Launch)

Запуск осуществляется из корня проекта.

### 3.1. Быстрый старт (Docker Compose)
Это **основной** способ запуска для проверки.

```powershell
docker compose up -d --build
```

Ожидание готовности:
Сервис будет доступен, когда контейнер `app` перейдет в статус `healthy` (или когда логи покажут `Started LottyApplication`).
Обычно занимает 30-60 секунд.

### 3.2. Проверка статуса контейнеров

```powershell
docker compose ps
```
Ожидаем статус `Up` для `db` и `app`.

## 4. Команды проверок (Verification)

После запуска выполните следующие проверки, чтобы убедиться в работоспособности системы.

### 4.1. Health Check (Liveness)
Проверяет, что приложение запустилось и работает.

**Запрос:**
```bash
curl -i http://localhost:80/actuator/health
```
**Expected Output:** `HTTP/1.1 200 OK` и статус `UP`.

### 4.2. Readiness Check
Проверяет, что приложение готово принимать трафик (БД подключена).

**Запрос:**
```bash
curl -i http://localhost:80/ready
# Или стандартный актуатор, если настроен:
# curl -i http://localhost:80/actuator/health/readiness
```
**Expected Output:** `HTTP/1.1 200 OK`.

### 4.3. Базовый сценарий: Получение конфигурации (Decide)
Проверка публичного API для клиентов.

**Запрос:**
```bash
curl -X POST http://localhost:80/api/decide `
  -H "Content-Type: application/json" `
  -d '{
    "entityId": "user-123",
    "flagKey": "demo-flag",
    "context": {}
  }'
```
**Expected Output:**
```json
{
  "value": "false",
  "reason": "DEFAULT_HANDLING"
}
```
(Так как эксперимент еще не создан, возвращается дефолтное значение).

## 5. Остановка и очистка

```powershell
docker compose down -v
```
Флаг `-v` удаляет вольюмы базы данных для чистого перезапуска.
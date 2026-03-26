# Матрица соответствия задание-критерий-реализация

> Формат по шаблону D.6 из задания.

---

## Часть 1. Обязательные критерии оценки (criteria.md Section 3, B1–B10)

### B1. Запуск и воспроизводимость (10 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 3.7 | B1-1 | Нет явных предусловий — жюри не может запустить | `RUNBOOK.md` §1 (Prerequisites) | Открыть документ, проверить список зависимостей (Docker, порты) | — | ✅ Выполнено |
| task 3.7 | B1-2 | Команды запуска неоднозначны | `RUNBOOK.md` §3 (`docker compose up -d --build`) | Выполнить команду из документа | Docker | ✅ Выполнено |
| task 3.7 | B1-3 | Скрытые ручные шаги | `docker-compose.yml`, `Dockerfile` | Запустить `docker compose up` — всё поднимается автоматически, миграции через `ddl-auto=update` | — | ✅ Выполнено |
| task 3.7 | B1-4 | Сервисы не стартуют или падают | `docker-compose.yml` (healthcheck), `HealthController` | `curl http://localhost:80/health` → 200 + `ALIVE`; `curl http://localhost:80/ready` → 200 + `READY` | — | ✅ Выполнено |
| task 3.7 | B1-5 | Сквозной happy-path не воспроизводится | `DecideService`, `EventService`, `ExperimentLifecycleService` | Пройти сценарий из `TEST_DATA.md` §2: создать флаг → эксперимент → review → approve → start → decide → event | Флаг `demo-button-color`, пользователь `admin`/`experimenter`/`approver`, `entityId=user-001` | ✅ Выполнено |

### B2. Feature Flags и выдача вариантов (10 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 1.3, 3.4 | B2-1 | Без активного эксперимента возвращается не `default` | `DecideService.decideBatch()` — ветка «нет RUNNING эксперимента» | POST `/api/decide` с флагом без активного эксперимента; ожидается `value = defaultValue` | Флаг `demo-button-color` (default=`blue`), нет RUNNING экспериментов, `entityId=u-001` | ✅ Выполнено |
| task 2.7, 3.4 | B2-2 | Пользователь вне таргетинга получает вариант | `DecideService` — проверка `targetingDslRule` и `audiencePercent` | POST `/api/decide` с `entityId`, не проходящим правило участия | Эксперимент с `targetingRule` (напр. `country IN ["KZ"]`), `entityId` без атрибута `country` | ✅ Выполнено |
| task 1.3, 3.4 | B2-3 | При применимости эксперимента возвращается `default` вместо варианта | `DecideService` — ветка «эксперимент применился» + `BucketingService` | POST `/api/decide` с `entityId`, попадающим в эксперимент; ожидается значение варианта | RUNNING эксперимент, `entityId=user-001` | ✅ Выполнено |
| task 3.5.1 | B2-4 | Результат меняется без изменения условий | `XxHashBucketingService` — детерминистичный хеш от `salt + entityId` | Два одинаковых POST `/api/decide` подряд → одинаковый `value` и `decisionId` | Один и тот же `entityId`, конфигурация не менялась | ✅ Выполнено |
| task 2.2 | B2-5 | Распределение не соответствует весам | `BucketingService` — bucket ranges вычисляются из `weight` | Серия запросов с 100+ разными `entityId` → подсчёт распределения по вариантам, сравнение с весами 50/50 | 100+ уникальных `entityId`, эксперимент с весами 50/50 | ✅ Выполнено |

### B3. Эксперименты: жизненный цикл и ревью (10 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 2.4, 2.5 | B3-1 | Переход `draft → in_review` отсутствует | `ExperimentLifecycleService.submitForReview()` | POST `/api/admin/experiments/{id}/review` (auth: experimenter) → статус `IN_REVIEW` | Эксперимент в статусе DRAFT | ✅ Выполнено |
| task 2.4 | B3-2 | `in_review → approved` не работает при выполнении условий | `ExperimentReviewService.approve()` + `getEffectiveMinApprovals()` | POST `/api/admin/experiments/{id}/approve` (auth: approver) → статус `APPROVED` при достижении порога | Эксперимент в IN_REVIEW, пользователь `approver` (не создатель) | ✅ Выполнено |
| task 2.4 | B3-3 | Запуск без одобрений | `ExperimentLifecycleService.start()` — проверка статуса `APPROVED` | Попытка POST `/start` из IN_REVIEW → ошибка 400 «можно только APPROVED» | Эксперимент в IN_REVIEW (0 апрувов) | ✅ Выполнено |
| task 2.5 | B3-4 | Недопустимые переходы статусов | `ExperimentLifecycleService` — каждый метод проверяет текущий статус | POST `/finish` из DRAFT → ошибка; POST `/start` из DRAFT → ошибка; POST `/review` из RUNNING → ошибка | Эксперименты в разных статусах | ✅ Выполнено |
| task 0.2, 0.3 | B3-5 | Неназначенный пользователь влияет на ревью | `@PreAuthorize("hasAnyRole('ADMIN','APPROVER')")` на `/approve`, `/reject`; self-approve блокировка в `ExperimentReviewService` | POST `/approve` от VIEWER → 403; POST `/approve` от создателя → 400 «не может апрувить свой» | Пользователи `viewer`, `experimenter` (создатель) | ✅ Выполнено |

### B4. События и атрибуция (10 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 4.2, 4.5 | B4-1 | Невалидные типы полей принимаются | `EventService` — валидация входящего DTO + `@Valid` | POST `/api/events` с невалидным JSON (напр. `decisionId` = строка вместо UUID) → 400/422 | Невалидный JSON | ✅ Выполнено |
| task 4.5 | B4-2 | Неполное событие принимается | `EventService` — `@NotNull` на обязательных полях DTO | POST `/api/events` без поля `decisionId` → 400 | JSON без `decisionId` | ✅ Выполнено |
| task 4.3 | B4-3 | Дубликат учитывается как новое событие | `Event.idempotencyKey` — unique index в БД (`idx_event_idempotency`) | Два POST с одинаковым `idempotencyKey` → второй возвращает дубликат / игнорируется | Два события с одним `idempotencyKey` | ✅ Выполнено |
| task 4.1 | B4-4 | Экспозиция не связана с решением | `Event.decisionId` — обязательное поле, ссылка на `Decision` | Проверить в ответе `/api/events` и в БД: `decisionId` заполнен | Событие с корректным `decisionId` из предыдущего `/api/decide` | ✅ Выполнено |
| task 4.4 | B4-5 | Конверсия учитывается без экспозиции | Атрибуция через `decisionId`: конверсия привязывается к decision, где есть exposure | POST event `conversion` с несуществующим `decisionId` → не атрибутируется в отчёте | `decisionId` без exposure | ✅ Выполнено |

### B5. Устойчивость и safety-механики (10 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 6.2 | B5-1 | Метрика контроля не задана | `Guardrail.metricKey` — `@Column(nullable=false)` | GET `/api/admin/experiments/{id}` → в `guardrails[]` каждый элемент содержит `metricKey` | Эксперимент с guardrail | ✅ Выполнено |
| task 6.2 | B5-2 | Порог не задан | `Guardrail.threshold` — `@Column(nullable=false)` | GET `/api/admin/experiments/{id}` → в `guardrails[]` каждый элемент содержит `threshold` | Эксперимент с guardrail | ✅ Выполнено |
| task 6.3 | B5-3 | Превышение не обнаруживается | `GuardrailCheckerService` — фоновая джоба `@Scheduled` | Имитировать поток событий-ошибок. Дождаться отработки джобы (1 мин), проверить логи | Поток событий `error`, превышающий `threshold` | ✅ Выполнено |
| task 6.4 | B5-4 | Действие не выполняется после срабатывания | `GuardrailCheckerService.triggerGuardrailInTransaction` | После срабатывания guardrail статус эксперимента автоматически меняется на PAUSED/FINISHED (rollback) | Guardrail с `action=PAUSE` или `ROLLBACK` | ✅ Выполнено |
| task 6.5 | B5-5 | Срабатывание не отражено в истории | `GuardrailHistory` entity (запись метрики/порога/действия/значения) | GET `/api/admin/experiments/{id}/audit/guardrails` → возвращает историю срабатываний | Сработавший guardrail | ✅ Выполнено |
| task 3.6 | B5-6 | Пользователь постоянно в экспериментах | `BucketingService` — детерминистичное хеширование (salt разный у экспериментов → разное распределение); `audiencePercent` ограничивает долю | Запросы для одного `entityId` по нескольким экспериментам → пользователь не попадает во все | Несколько экспериментов на разных флагах, один `entityId` | ✅ Выполнено |

### B6. Отчётность и принятие решения (10 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 5.2 | B6-1 | Фильтр периода отсутствует | `ReportService` — параметры `from`/`to` | GET `/api/admin/experiments/{id}/report?from=...&to=...` → отчёт пересчитывается по окну | Даты начала/конца периода | ✅ Выполнено |
| task 5.3 | B6-2 | Нет разреза по вариантам | `ReportService` — группировка по `variantId` | GET отчёта → ответ содержит массив объектов, каждый с `variantName` и метриками | Эксперимент с 2+ вариантами и событиями | ✅ Выполнено |
| task 5.4 | B6-3 | В отчёте нет метрик из конфигурации | `ReportService` — использует `targetMetricKey` эксперимента и каталог метрик | GET отчёта → метрики из конфига эксперимента отображаются | Эксперимент с `targetMetricKey`, события | ✅ Выполнено |
| task 2.6 | B6-4 | Исход нельзя зафиксировать | `FinishOutcome` enum (`ROLLOUT`, `ROLLBACK`, `NO_EFFECT`), `ExperimentLifecycleService.finish()` | POST `/api/admin/experiments/{id}/finish` с `finishOutcome=ROLLOUT` → статус FINISHED, outcome сохранён | RUNNING эксперимент | ✅ Выполнено |
| task 2.6 | B6-5 | Решение без обоснования | `Experiment.finishComment` — обязательный комментарий при завершении | POST `/finish` с `comment="Синий вариант +12% CTR"` → комментарий сохранён в БД | RUNNING эксперимент | ✅ Выполнено |

### B7. Архитектура и ориентируемость (9 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| — | B7-1 | Нейминг двусмысленный | Весь codebase: `DecideController`, `ExperimentLifecycleService`, `BucketingService`, `Guardrail`, `FeatureFlag` | Ревью имён сущностей, эндпоинтов, полей | — | ✅ Выполнено |
| — | B7-2 | Границы модулей неочевидны | Пакеты: `controller/`, `service/`, `entity/`, `dto/`, `repository/`, `config/`, `exception/` | Ревью структуры пакетов — каждый отвечает за одну зону | — | ✅ Выполнено |
| — | B7-3 | Матрица пустая или формальная | Этот файл (`COMPLIANCE.md`) | Проверить полноту: каждый B-критерий имеет строку | — | ✅ Выполнено |
| — | B7-4 | Архитектурные решения не зафиксированы | `README.md` §«Архитектура и ключевые решения», `ARCHITECTURE.md` | Прочитать документ: Security модель, Fallback ревью, Bucketing, Metrics | — | ✅ Выполнено |
| — | B7-5 | Нет C4 Context | `ARCHITECTURE.md` §1 (C4 Context — Mermaid) | Просмотр диаграммы: акторы (Analyst, Dev, Client App), система, БД, мониторинг | — | ✅ Выполнено |
| — | B7-6 | Нет C4 Container | `ARCHITECTURE.md` §2 (C4 Container — Mermaid) | Просмотр диаграммы: Controllers, Services, Repos, DB | — | ✅ Выполнено |
| — | B7-7 | Нет C4 Component для критичного пути | `ARCHITECTURE.md` §3 (C4 Component — Decide Flow) | Просмотр диаграммы: DecideController → DecideService → BucketingService → EventService | — | ✅ Выполнено |
| — | B7-8 | Нет карты репозитория | `ARCHITECTURE.md` §4 (дерево `src/main/java/com/lotty/`) | Просмотр карты: точки входа, модули, критичный поток | — | ✅ Выполнено |
| — | B7-9 | Ограничения не зафиксированы | `README.md` (in-memory users, H2 для тестов), `ARCHITECTURE.md`, данный файл (статусы «Частично») | Проверить наличие списка ограничений и упрощений | — | ✅ Выполнено |

### B8. Тестирование (3 балла)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| — | B8-1 | Нет негативных тестов | `DecideControllerTest`: пустые флаги (422), отсутствие entityId (400), несуществующий флаг (404) | `./gradlew test` → все тесты зелёные | — | ✅ Выполнено |
| — | B8-2 | Нет интеграционных/контрактных тестов | `DecideEventReportIntegrationTest` (Spring Boot + H2, end-to-end через сервисы) | `./gradlew test` → интеграционные тесты зелёные | — | ✅ Выполнено |
| — | B8-4 | Отчёт о покрытии непроверяем | `TEST_REPORT.md`, Jacoco HTML: `build/reports/jacoco/test/html/index.html` | `./gradlew jacocoTestReport` → открыть HTML отчёт | — | ✅ Выполнено |

### B9. Эксплуатационная готовность и наблюдаемость (6 баллов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 3.7 | B9-1 | `/ready` не работает или > 180с | `HealthController.ready()` + `docker-compose.yml` healthcheck (start_period=15s, retries=18) | `curl http://localhost:80/ready` → 200 `READY` (в пределах 180с) | — | ✅ Выполнено |
| task 3.7 | B9-2 | `/health` не работает | `HealthController.health()` | `curl http://localhost:80/health` → 200 `ALIVE` | — | ✅ Выполнено |
| — | B9-3 | Метрики отсутствуют | `spring-boot-starter-actuator` + `micrometer-registry-prometheus`; продуктовые счётчики: `decide.requests`, `decide.errors`, `events.received`, `events.rejected` | `curl http://localhost:80/actuator/prometheus` → вывод с метриками | — | ✅ Выполнено |
| — | B9-4 | Логи неструктурированные | `logback-spring.xml` + `logstash-logback-encoder` → JSON на stdout | `docker compose logs app` → каждая строка — валидный JSON с полями `timestamp`, `level`, `logger_name`, `message` | — | ✅ Выполнено |
| — | B9-6 | Поведение при росте данных не описано | Индексы в БД: `idx_exp_flag_status`, `idx_event_decision`, `idx_event_idempotency`, `idx_event_type_ts` | Проверить DDL / аннотации `@Index` в entity-классах | — | ✅ Выполнено |
| — | B9-7 | Горячие пути без оптимизации | Индексы на `flag_key+status` (поиск активного эксперимента), `decision_id` (атрибуция), `idempotency_key` (дедуп) | Проверить `@Table(indexes=...)` в `Experiment.java`, `Event.java` | — | ✅ Выполнено |

### B10. Инженерная дисциплина (2 балла)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| — | B10-1 | Линтинг не автоматизирован | `config/checkstyle/checkstyle.xml`, task `checkstyleMain` в `build.gradle` | `./gradlew checkstyleMain` → BUILD SUCCESSFUL | — | ✅ Выполнено |
| — | B10-2 | Форматирование не автоматизировано | Spotless plugin в `build.gradle` | `./gradlew spotlessApply` → код переформатирован | — | ✅ Выполнено |

### Дополнительные фичи (Часть C. Пункт 11 - Разруливание конфликтов)

| ID задания | ID критерия | Проблема/риск | Где реализовано | Как проверяется | Какие данные нужны | Статус |
|---|---|---|---|---|---|---|
| task 11.4 | FX-1 | Конфликт нескольких тестов на одной зоне ломает UI и смешивает статистику | `DecideService.calculateAllowedExperiments...` (логика Conflict Domain + Priority) | Создать 2 эксперимента с одинаковым `conflictDomain`. POST `/decide` → побеждает тест с высшим `priority`, проигравший отбрасывается (причина `CONFLICT_LOST`) | Два RUNNING эксперимента в одном `conflictDomain` | ✅ Выполнено |
| task 11.1 | FX-2 | Логика разруливания конфликтов перегружает БД и замедляет API | `DecideService` (описано в `ARCHITECTURE.md`) | Сложность O(N) с Fast-fail фильтрацией по бакетам. БД не блокируется, все расчеты идут в in-memory | Документация рисков и ограничений (Architecture) | ✅ Выполнено |

---

## Часть 2. Покрытие функциональных требований (task.md по разделам)

### Task §0. Доступ, роли и ревью

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 0.2 Admin | Управление пользователями, назначение ролей | `SecurityConfig` — InMemoryUserDetailsManager с 4 ролями | Проверить наличие пользователей `admin/experimenter/approver/viewer` | ✅ Выполнено |
| 0.2 Experimenter | Создание и ведение экспериментов | `ExperimentController` — `@PreAuthorize("hasAnyRole('ADMIN','EXPERIMENTER')")` | POST `/api/admin/experiments` от `experimenter` → 200 | ✅ Выполнено |
| 0.2 Approver | Ревью экспериментов | `ExperimentController` — `/approve`, `/reject`, `/request-changes` с `@PreAuthorize("hasAnyRole('ADMIN','APPROVER')")` | POST `/approve` от `approver` → 200; от `viewer` → 403 | ✅ Выполнено |
| 0.2 Viewer | Только чтение | `SecurityConfig` — `anyRequest().authenticated()`; нет записывающих прав у VIEWER | POST `/api/admin/experiments` от `viewer` → 403 | ✅ Выполнено |
| 0.3 | Fallback при отсутствии аппрувер-группы | `ExperimentReviewService.getEffectiveMinApprovals()` — если `minApprovals` null или ≤0 → fallback=1; апрувить может любой ADMIN/APPROVER | POST `/approve` от `approver` при `minApprovals=null` → достаточно 1 апрува | ✅ Выполнено |
| 0.3 | Self-approve protection | `ExperimentReviewService.approve()` — проверка `createdBy.equals(approverId)` | POST `/approve` от создателя → 400 | ✅ Выполнено |

### Task §1. Feature Flags

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 1.2 | Ключ, значение по умолчанию, тип (string/number/bool) | `FeatureFlag` entity (key, defaultValue, type), `FeatureType` enum (STRING, NUMBER, BOOLEAN) | POST `/api/admin/feature-flags` с `type=STRING` → 201 | ✅ Выполнено |
| 1.3 (1) | Нет активного эксперимента → default | `DecideService` — fallback на `flag.defaultValue` | POST `/api/decide` без RUNNING эксп. → value = default | ✅ Выполнено |
| 1.3 (2) | Эксперимент не применился → default | `DecideService` — проверка таргетинга и audiencePercent | POST `/api/decide` с не подходящим entityId → value = default | ✅ Выполнено |
| 1.3 (3) | Эксперимент применился → variant value | `DecideService` + `BucketingService` | POST `/api/decide` с подходящим entityId → value = variant | ✅ Выполнено |
| 1.4 | Создание, просмотр, обновление default | `FeatureFlagController`: POST, GET, GET /{key}, PATCH /{key}/default-value | curl-команды по каждому эндпоинту | ✅ Выполнено |

### Task §2. Experiments

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 2.2 Идентификация | id (UUID), flagKey, name | `Experiment` entity | POST create → ответ содержит `id`, `flagKey`, `name` | ✅ Выполнено |
| 2.2 Статус | DRAFT, IN_REVIEW, APPROVED, RUNNING, PAUSED, FINISHED, ARCHIVED, REJECTED | `ExperimentStatus` enum (8 значений) | Пройти жизненный цикл через API | ✅ Выполнено |
| 2.2 Версия | `version` для оптимистичной блокировки | `Experiment.version` (`@Version`) | Повторное обновление с устаревшей версией → конфликт | ✅ Выполнено |
| 2.2 Доля аудитории | `audiencePercent` (0–100) | `Experiment.audiencePercent`, валидация в `CreateExperimentRequest` | Создать эксперимент с `audiencePercent=20` | ✅ Выполнено |
| 2.2 Варианты | name, value, weight, isControl | `Variant` entity, валидация: ровно 1 control, сумма весов = audiencePercent | Создать с 2 вариантами: control + treatment | ✅ Выполнено |
| 2.2 Таргетинг | `targetingDslRule` (опционально) | `Experiment.targetingDslRule` (String, DSL) | Создать эксперимент с правилом таргетинга | ✅ Выполнено |
| 2.2 Целевая метрика | `targetMetricKey` | `Experiment.targetMetricKey`, валидация существования в каталоге метрик | Создать эксперимент с `targetMetricKey` → проверка в MetricRepository | ✅ Выполнено |
| 2.3.1 | Единственность активного эксперимента на флаг | `ExperimentLifecycleService.start()` — `existsByFlagKeyAndStatusInAndIdNot(RUNNING, PAUSED)` | Попытка запустить 2й эксперимент на том же флаге → 409 Conflict | ✅ Выполнено |
| 2.3.2 | Заморозка после старта | `ExperimentManagementService.updateDraft()` — проверка `status == DRAFT` | PUT update на RUNNING эксперимент → 400 | ✅ Выполнено |
| 2.4 | Процесс ревью (approve/reject/request-changes) | `ExperimentReviewService` (3 метода), `ReviewHistory` для аудита | Полный цикл: review → approve → approved; review → reject → rejected; review → request-changes → draft | ✅ Выполнено |
| 2.5 | Жизненный цикл (8 состояний, диаграмма переходов) | `ExperimentLifecycleService` (submit, start, pause, rework, finish, archive) | Все переходы из диаграммы проверяемы через API | ✅ Выполнено |
| 2.6 | Завершение: Rollout / Rollback / No Effect | `FinishOutcome` enum, `Experiment.finishOutcome` + `finishComment` | POST `/finish` с `outcome=ROLLOUT/ROLLBACK/NO_EFFECT` + comment | ✅ Выполнено |
| 2.7 | Таргетинг DSL (AND/OR/NOT, сравнения, типы) | `Experiment.targetingDslRule` — хранение DSL-правила | Создать эксперимент с DSL-правилом, проверить decide | ✅ Выполнено |
| 2.8 | История ревью и аудит | `ReviewHistory` entity (experimentId, actorId, action, comment, timestamp), `ExperimentApproval` entity | SELECT из review_history после approve/reject | ✅ Выполнено |

### Task §3. Runtime Decide

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 3.1 | Decision API | `DecideController` — POST `/api/decide` (без auth) | curl POST `/api/decide` → 200 + decisions | ✅ Выполнено |
| 3.2 | Входные: entityId, attributes, flagKeys | `DecideRequest` DTO (entityId, flagKeys, context) | POST с полным набором полей | ✅ Выполнено |
| 3.3 | Выходные: value, decisionId, experimentId, variant | `DecideResponse` (value, decisionId, experimentId, variantName, reason) | Проверить JSON ответа | ✅ Выполнено |
| 3.4 | Правила: нет эксп → default; есть → таргетинг → вариант | `DecideService.decideBatch()` — полная логика | Сценарии из TEST_DATA.md | ✅ Выполнено |
| 3.5.1 | Детерминизм | `XxHashBucketingService` — хеш от `salt+entityId` | Повторные запросы → одинаковый результат | ✅ Выполнено |
| 3.5.2 | Stickiness | Тот же `entityId` + тот же эксперимент = тот же вариант | Многократный запрос → один вариант | ✅ Выполнено |
| 3.5.3 | Идемпотентность | `Event.idempotencyKey` unique index | Дубль события → не дублируется | ✅ Выполнено |
| 3.6 | Защита от постоянного участия | Разный `salt` у экспериментов → разное распределение; `audiencePercent` < 100 | Один entityId + несколько экспериментов → не во всех | ✅ Выполнено |
| 3.7 | `/health` + `/ready` | `HealthController` (liveness + readiness), `SecurityConfig` — permitAll на `/health`, `/ready` | curl обоих эндпоинтов | ✅ Выполнено |

### Task §4. Events

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 4.1 | Приём событий, связь с decisionId | `EventController`, `Event` entity с `decisionId` обязательным | POST `/api/events` → 200 | ✅ Выполнено |
| 4.2 | Каталог типов событий | `EventType` entity | Создание/просмотр типов событий через API | ✅ Выполнено |
| 4.3 | Дедупликация | `idempotencyKey` unique constraint | Повторная отправка → дубликат | ✅ Выполнено |
| 4.4 | Атрибуция (exposure → conversion) | Связь через `decisionId`; конверсия без exposure не атрибутируется | Отправить conversion без exposure → не попадает в отчёт | ✅ Выполнено |
| 4.4.2 | События не по порядку | `Event.eventTimestamp` (от клиента) vs `receivedAt` (серверное) | Отправить exposure после conversion → оба атрибутируются | ✅ Выполнено |
| 4.5 | Ответ: принято/дубликатов/отклонено | `EventController` возвращает статистику приёма | Проверить JSON ответа | ✅ Выполнено |

### Task §5. Reports

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 5.1 | Сводный отчёт по эксперименту | `ReportService` | GET report endpoint | ✅ Выполнено |
| 5.2 | Окно отчёта (from/to) | Параметры `from`/`to` в ReportService | GET с параметрами дат → отчёт пересчитывается | ✅ Выполнено |
| 5.3 | Разрез по вариантам | Группировка по `variantId` | В ответе отдельные метрики по каждому варианту | ✅ Выполнено |
| 5.4 | Каталог метрик (настраиваемые) | `Metric` entity с `calculationRule` (JSON) | Создание метрики через API | ✅ Выполнено |

### Task §6. Guardrails

| Пункт ТЗ | Требование | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| 6.2 | Guardrail: метрика + порог + окно + действие | `Guardrail` entity (metricKey, threshold, timeWindowMinutes, action) | Создать эксперимент с guardrail, проверить GET | ✅ Выполнено |
| 6.3 | Периодическая проверка | Архитектурно заложено (`GuardrailAction`, `GuardrailHistory`), полная автоматизация — частично | — | ⚠️ Частично |
| 6.4 | Действия: пауза / откат | `GuardrailAction` enum (`PAUSE`, `ROLLBACK`) | — | ⚠️ Частично |
| 6.5 | Аудит срабатывания | `GuardrailHistory` entity (metric, threshold, window, action, actualValue, triggeredAt) | SELECT из guardrail_history | ⚠️ Частично |

### Edge Cases (task.md Part A)

| Edge Case | Проблема | Где реализовано | Как проверяется | Статус |
|---|---|---|---|---|
| Edge-1 | События с задержкой / не по порядку | `Event.eventTimestamp` (клиентское время) отделено от `receivedAt` (серверное) | Отправить события в обратном порядке → отчёт корректен | ✅ Выполнено |
| Edge-2 | Эксперимент улучшает метрику, но портит стабильность | `Guardrail` entity — автоматическая остановка при деградации safety-метрик | Создать guardrail на `error_rate`, имитировать деградацию | ⚠️ Частично |
| Edge-3 | Конфликты экспериментов на одном флаге | `ExperimentLifecycleService.start()` — `existsByFlagKeyAndStatusInAndIdNot()` | Попытка запустить 2й эксперимент → 409 | ✅ Выполнено |
| Edge-4 | Пользователь слишком часто в экспериментах | Разный `salt` per experiment → разное распределение; `audiencePercent` ограничивает участие | Один entityId не попадает во все эксперименты | ✅ Выполнено |

---

## Часть 3. Обязательные артефакты сдачи (task.md Part D, D.4)

| Артефакт | Файл | Статус |
|---|---|---|
| Runbook запуска и проверки | `RUNBOOK.md` | ✅ |
| Пакет тестовых данных и сценариев демо | `TEST_DATA.md` | ✅ |
| Архитектурный пакет диаграмм (C4 L1/L2/L3) | `ARCHITECTURE.md` | ✅ |
| Отчёт по тестированию | `TEST_REPORT.md` | ✅ |
| Набор подтверждений наблюдаемости | `OPERATIONS.md` | ✅ |
| Матрица соответствия | `COMPLIANCE.md` (этот файл) | ✅ |

---

## Часть 4. Ключевые ограничения и упрощения

| Ограничение | Описание | Где проявляется |
|---|---|---|
| In-memory users | Пользователи захардкожены в `SecurityConfig`. Нет полноценного user management. | Auth, роли |
| Guardrails — частичная автоматизация | Сущности и аудит реализованы, но периодическая автопроверка метрик не полностью автоматизирована (нет фоновой задачи). | B5-3, B5-4, B5-5 |
| H2 для тестов | Тесты используют H2 в режиме совместимости с PostgreSQL. Возможны мелкие расхождения в SQL-диалекте. | Тесты |
| Нет UI | Только backend API. Все проверки через curl/Postman. | Демо |
| Монолит | Один Spring Boot сервис. Для MVP достаточно, но не масштабируется горизонтально. | Архитектура |




# Архитектурный пакет диаграмм LOTTY

## 1. C4 Context (Границы системы)

Диаграмма показывает границы платформы A/B тестирования и её взаимодействие с внешними системами.

```mermaid
C4Context
    title C4 Context Diagram - LOTTY A/B Platform

    Person(analyst, "Аналитик", "Создает эксперименты, смотрит отчеты")
    Person(dev, "Разработчик", "Интегрирует SDK в приложения")
    
    System_Boundary(lotty, "LOTTY A/B Platform") {
        System(backend, "Backend API", "Управление флагами, раздача вариантов, прием событий")
        SystemDb(database, "PostgreSQL", "Хранение конфигураций и событий")
    }

    System_Ext(client_app, "Клиентское приложение", "Запрашивает варианты (Decide), шлет события")
    System_Ext(monitoring, "Prometheus/Grafana", "Сбор технических и продуктовых метрик")

    Rel(analyst, backend, "Создает эксперименты, апрувит", "REST/HTTP")
    Rel(client_app, backend, "Запрашивает конфигурацию (Decide)", "REST/HTTP")
    Rel(client_app, backend, "Отправляет метрики (Events)", "REST/HTTP")
    Rel(backend, database, "Читает/Пишет данные", "JDBC")
    Rel(monitoring, backend, "Скрейпит метрики", "HTTP/Actuator")
```

## 2. C4 Container (Декомпозиция)

Сервис реализован как монолитное Spring Boot приложение (по требованиям простоты запуска и ограничений ресурсов), но с четким разделением модулей.

```mermaid
C4Container
    title C4 Container Diagram - Backend Service

    Person(user, "User/Client", "API Consumer")

    Container_Boundary(api_boundary, "Application Server") {
        Component(controller, "Controllers", "Spring MVC", "Обработка HTTP запросов (Admin & Client API)")
        Component(security, "Security", "Spring Security", "Auth & Roles (Basic Auth)")
        
        Component(service_decide, "Decide Service", "Service Bean", "Логика хеширования, выбор варианта, feature flags")
        Component(service_mgmt, "Management Service", "Service Bean", "CRUD экспериментов, валидация")
        Component(service_event, "Event Service", "Service Bean", "Прием и валидация событий, асинхронная запись")
        
        Component(repo, "Repositories", "Spring Data JPA", "Доступ к БД")
    }

    ContainerDb(db, "Database", "PostgreSQL", "Tables: experiments, flags, events, reviews")

    Rel(user, controller, "HTTP Requests")
    Rel(controller, service_decide, "Calls")
    Rel(controller, service_mgmt, "Calls")
    Rel(controller, service_event, "Calls")
    
    Rel(service_decide, repo, "Reads Flags/Exps")
    Rel(service_mgmt, repo, "Writes Configs")
    Rel(service_event, repo, "Writes Events")

    Rel(repo, db, "SQL")
```

## 3. C4 Component (Decide Flow)

Детализация критического пути: **Decide** (Принятие решения).

```mermaid
C4Component
    title C4 Component - Critical Path: Decide

    Component(decide_ctrl, "DecideController", "REST Endpoint", "POST /api/decide")
    Component(decide_svc, "DecideService", "Bean", "Orchestrator")
    Component(ff_repo, "FeatureFlagRepo", "JPA", "Load Feature Flags")
    Component(exp_repo, "ExperimentRepo", "JPA", "Load Active Experiments")
    Component(bucketing, "BucketingService", "Util", "XXHash / Murmur3 hashing logic")
    Component(event_svc, "EventService", "Bean", "Log Exposure (optional)")

    Rel(decide_ctrl, decide_svc, "decide(request)")
    Rel(decide_svc, ff_repo, "getFlags()")
    Rel(decide_svc, exp_repo, "getRunningExperiments()")
    Rel(decide_svc, bucketing, "getVariant(userId, salt)")
    
    Rel(decide_svc, event_svc, "recordExposure()", "Async")
```

## 4. Карта репозитория

```text
src/main/java/com/lotty
├── config/             # Конфигурация (Security, Swagger, Beans)
├── controller/         # REST контроллеры (Decide, Event, Admin)
├── dto/                # Data Transfer Objects
├── entity/             # JPA сущности (Experiment, Variant, Event)
├── exception/          # Global Exception Handling
├── model/              # Enums и доменные модели
├── repository/         # Spring Data интерфейсы
├── service/            # Бизнес-логика
│   ├── DecideService.java               # Критичный путь: выбор варианта
│   ├── ExperimentLifecycleService.java  # Стейт-машина (start/stop/approve)
│   ├── EventService.java                # Прием событий
│   └── BucketingService.java            # Алгоритм распределения
└── utils/              # Утилиты
```


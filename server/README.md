# Kanban Board — Серверная часть

## Описание проекта

Серверная часть клиент-серверного приложения «Kanban Board» для командного управления задачами. Сервер реализован на Java 21 / Spring Boot и предоставляет REST API и WebSocket/STOMP интерфейс для real-time синхронизации между клиентами. Клиент написан на JavaFX.

## Технологический стек

| Технология | Назначение |
|---|---|
| Java 21 | Язык программирования; виртуальные потоки для масштабируемости |
| Spring Boot 4 | Фреймворк приложения: IoC, автоконфигурация, встроенный Tomcat |
| Spring Security | JWT-аутентификация, авторизация на основе ролей |
| Spring Data JPA / Hibernate | ORM, работа с PostgreSQL через репозитории |
| Spring WebSocket / STOMP | Real-time рассылка событий доски подключённым клиентам |
| PostgreSQL 16 | Реляционная СУБД; UUID-ключи, timestamptz, оптимистическая блокировка |
| Flyway | Версионированные миграции схемы базы данных |
| jjwt 0.12 | Генерация и валидация JWT access-токенов |
| MapStruct 1.6 | Генерация кода маппинга Entity ↔ DTO на этапе компиляции |
| Lombok | Устранение шаблонного кода (геттеры, конструкторы, билдеры) |
| springdoc-openapi | Автоматическая генерация Swagger UI из аннотаций контроллеров |
| Testcontainers | Интеграционные тесты с реальной PostgreSQL в Docker-контейнере |
| Mockito | Юнит-тесты сервисного слоя с мок-объектами |
| Docker / Docker Compose | Контейнеризация и оркестрация сервисов |

## Архитектура

**Клиент-серверная архитектура** с двумя каналами связи:
- **REST API** — синхронные операции CRUD (создание досок, карточек, управление участниками)
- **WebSocket / STOMP** — асинхронная рассылка событий (`/topic/boards/{boardId}`) для real-time обновления UI у всех участников доски

**Слои серверной части:**
```
Controller → Service → Repository → Database
```

**Package-by-feature структура:**
```
ru.diplom.server/
├── controllers/    REST-контроллеры (AuthController, BoardController, CardController, ...)
├── services/       Бизнес-логика (AuthService, BoardService, CardService, ...)
├── repositories/   Spring Data JPA репозитории
├── models/         JPA-сущности и enum-ы
├── dto/            Records для запросов и ответов API (с Jakarta Validation)
├── mappers/        MapStruct-интерфейсы Entity ↔ DTO
├── security/       JWT-фильтр, UserDetails, SecurityConfig
├── websocket/      WebSocketConfig, STOMP-перехватчик, публикация событий
├── exceptions/     Кастомные исключения и GlobalExceptionHandler (RFC 7807)
└── logging/        RequestLoggingFilter с MDC (requestId, userId)
```

## Архитектурные решения

**Package-by-feature vs package-by-layer.** Модули группируются по доменным сущностям (`auth`, `board`, `card`), а не по техническим слоям (`controllers`, `services`). Это улучшает cohesion и упрощает навигацию при росте проекта: все файлы одной функции находятся рядом.

**UUID vs Long для первичных ключей.** UUID позволяет генерировать идентификаторы на клиенте ещё до отправки на сервер, исключает коллизии при слиянии данных из нескольких источников и безопаснее в URL (нельзя перебрать последовательные значения).

**Fractional indexing для позиций.** Позиции карточек и колонок хранятся как `double`. При вставке между двумя элементами новая позиция = среднее значение соседних. Это избавляет от перезаписи позиций всех элементов при каждом drag-and-drop — достаточно обновить одну запись.

**`@TransactionalEventListener(AFTER_COMMIT)`.** WebSocket-события рассылаются только после успешного коммита транзакции. Если транзакция откатилась — клиенты не получают некорректных обновлений о несуществующих изменениях.

**Refresh token rotation.** При каждом обновлении access-токена старый refresh-токен отзывается и выдаётся новый. Если украденный токен попытаются использовать после rotation, сервер обнаружит повторное использование и отзовёт всю цепочку.

**Виртуальные потоки Java 21.** Включены одной строкой конфигурации (`spring.threads.virtual.enabled: true`). Позволяют серверу обрабатывать тысячи одновременных подключений без перехода на реактивный стек и без пула потоков с ограниченным размером.

**Оптимистическая блокировка на `Card`.** Поле `version` автоматически инкрементируется при каждом обновлении (`@Version`). Если два пользователя одновременно редактируют карточку, второй получит HTTP 409 с сообщением о конфликте и должен перезагрузить актуальную версию перед повторной попыткой.

## Запуск

### Docker Compose (рекомендуемый способ)

```bash
docker compose up -d
```

Поднимает PostgreSQL и приложение. По умолчанию используется профиль `prod`.

### Локально (профиль dev)

Требуется запущенный PostgreSQL на `localhost:5432` с базой `kanban`.

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

### Переменные окружения

| Переменная | Описание | Значение по умолчанию |
|---|---|---|
| `DB_USERNAME` | Пользователь PostgreSQL | `kanban` |
| `DB_PASSWORD` | Пароль PostgreSQL | `kanban` |
| `JWT_SECRET` | Секрет для подписи JWT | `my-super-secret-key-...` (только для разработки) |

### Тесты

```bash
./gradlew test
```

Интеграционные тесты запускают PostgreSQL в Docker-контейнере через Testcontainers — внешняя БД не нужна.

## API-документация

После запуска Swagger UI доступен по адресу: `http://localhost:8080/swagger-ui.html`

OpenAPI JSON: `http://localhost:8080/api-docs`

## Демо-данные

Демо-данные подгружаются только при активном профиле `demo`:

```bash
./gradlew bootRun --args='--spring.profiles.active=dev,demo'
```

Миграция `V2__seed_demo_data.sql` из `db/migration-demo/` создаёт:
- Пользователь `demo1` / `demo1@test.com` / пароль `demo123` (владелец доски)
- Пользователь `demo2` / `demo2@test.com` / пароль `demo123` (редактор)
- Доска «Демо-проект» с колонками «To Do», «In Progress», «Done» и набором карточек

## Структура проекта

```
server/
├── src/
│   ├── main/
│   │   ├── java/ru/diplom/server/
│   │   │   ├── ServerApplication.java          Точка входа Spring Boot
│   │   │   ├── controllers/                    REST-контроллеры
│   │   │   ├── services/                       Бизнес-логика
│   │   │   ├── repositories/                   Spring Data JPA репозитории
│   │   │   ├── models/                         JPA-сущности и enum-ы
│   │   │   ├── dto/                            DTO (Java records) по модулям
│   │   │   ├── mappers/                        MapStruct маппинг Entity ↔ DTO
│   │   │   ├── security/                       JWT-аутентификация, SecurityConfig
│   │   │   ├── websocket/                      WebSocket/STOMP, доменные события
│   │   │   ├── exceptions/                     Кастомные исключения, GlobalExceptionHandler
│   │   │   └── logging/                        RequestLoggingFilter + MDC
│   │   └── resources/
│   │       ├── application.yml                 Базовая конфигурация
│   │       ├── application-dev.yml             Dev: SQL-лог, DEBUG
│   │       ├── application-prod.yml            Prod: env vars, INFO, Swagger отключён
│   │       ├── logback-spring.xml              Настройка логирования
│   │       ├── db/migration/
│   │       │   └── V1__init.sql                DDL-схема всех таблиц
│   │       └── db/migration-demo/
│   │           └── V2__seed_demo_data.sql      Демо-данные (профиль demo)
│   └── test/
│       └── java/ru/diplom/server/
│           ├── BaseIntegrationTest.java        Базовый класс с Testcontainers
│           ├── controller/                     Интеграционные тесты контроллеров
│           └── service/                        Юнит-тесты сервисов (Mockito)
├── Dockerfile                                  Multi-stage сборка
├── docker-compose.yml                          PostgreSQL + приложение
├── docker-compose.override.yml                 Dev-overrides (проброс порта БД)
└── build.gradle                                Gradle-конфигурация
```

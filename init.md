//# Структура проекта Kanban (diplom)

Монорепозиторий содержит два модуля: `server` (Spring Boot REST + WebSocket) и `client` (JavaFX десктоп).

---

## Обзор технологий

| Модуль | Язык | Основные фреймворки / библиотеки |
|--------|------|----------------------------------|
| server | Java 21 | Spring Boot 4.0.5, Spring Security, Spring Data JPA, Spring WebSocket (STOMP), Flyway, MapStruct, Lombok, JJWT 0.12, springdoc-openapi, PostgreSQL, Testcontainers |
| client | Java 21 | JavaFX 21.0.4 (controls + FXML), Jackson 2.18, Spring Messaging/WebSocket (STOMP-клиент), Tyrus standalone, Logback |

---

## Сервер (`server/`)

```
server/
├── build.gradle
└── src/
    ├── main/
    │   ├── java/ru/diplom/server/
    │   │   ├── ServerApplication.java          # точка входа Spring Boot
    │   │   ├── config/
    │   │   │   ├── AdminBootstrapProperties.java  # @ConfigurationProperties для bootstrap-admin
    │   │   │   └── AdminBootstrapRunner.java      # создаёт admin-пользователя при первом запуске
    │   │   ├── controllers/
    │   │   │   ├── AuthController.java          # /api/auth
    │   │   │   ├── BoardController.java         # /api/boards
    │   │   │   ├── CardController.java          # /api/cards, /api/columns/{id}/cards, /api/me/cards
    │   │   │   ├── ColumnController.java        # /api/boards/{boardId}/columns
    │   │   │   ├── CommentController.java       # /api/cards/{cardId}/comments
    │   │   │   ├── LabelController.java         # /api/boards/{boardId}/labels
    │   │   │   └── AdminUserController.java     # /api/admin/users
    │   │   ├── dto/
    │   │   │   ├── activity/  ActivityResponse
    │   │   │   ├── admin/     CreateUserRequest
    │   │   │   ├── auth/      LoginRequest · RefreshRequest · AuthResponse · UserResponse
    │   │   │   ├── board/     CreateBoardRequest · UpdateBoardRequest · AddMemberRequest
    │   │   │   │              BoardResponse · BoardDetailResponse · BoardMemberResponse
    │   │   │   ├── card/      CreateCardRequest · UpdateCardRequest · MoveCardRequest
    │   │   │   │              CardResponse · CardDetailResponse · AssignedCardResponse
    │   │   │   ├── column/    CreateColumnRequest · UpdateColumnRequest · MoveColumnRequest · ColumnResponse
    │   │   │   ├── comment/   CreateCommentRequest · UpdateCommentRequest · CommentResponse
    │   │   │   ├── label/     CreateLabelRequest · LabelResponse
    │   │   │   └── websocket/ BoardEvent
    │   │   ├── models/
    │   │   │   ├── UserEntity
    │   │   │   ├── RefreshTokenEntity
    │   │   │   ├── BoardEntity
    │   │   │   ├── BoardMemberEntity
    │   │   │   ├── BoardColumnEntity
    │   │   │   ├── CardEntity
    │   │   │   ├── LabelEntity
    │   │   │   ├── CommentEntity
    │   │   │   ├── ActivityEntity
    │   │   │   └── enums/  ActivityAction · BoardRole · Priority · UserRole
    │   │   ├── repositories/
    │   │   │   ├── UserRepository
    │   │   │   ├── RefreshTokenRepository
    │   │   │   ├── BoardRepository
    │   │   │   ├── BoardMemberRepository
    │   │   │   ├── BoardColumnRepository
    │   │   │   ├── CardRepository
    │   │   │   ├── LabelRepository
    │   │   │   ├── CommentRepository
    │   │   │   └── ActivityRepository
    │   │   ├── services/
    │   │   │   ├── AuthService          # login / refresh / logout / me
    │   │   │   ├── BoardService         # CRUD досок, участники, активность
    │   │   │   ├── BoardColumnService   # CRUD колонок, позиционирование
    │   │   │   ├── CardService          # CRUD карточек, перемещение, метки
    │   │   │   ├── CommentService
    │   │   │   ├── LabelService
    │   │   │   ├── ActivityService      # запись и выборка ленты активности
    │   │   │   ├── AdminUserService     # создание / список / удаление пользователей
    │   │   │   └── PresenceService      # отслеживание online-участников доски
    │   │   ├── mappers/
    │   │   │   ├── ActivityMapper · BoardMapper · BoardColumnMapper
    │   │   │   ├── CardMapper · CommentMapper · LabelMapper · UserMapper
    │   │   ├── security/
    │   │   │   ├── JwtService                  # генерация / валидация access-токена
    │   │   │   ├── JwtAuthenticationFilter     # OncePerRequestFilter → SecurityContext
    │   │   │   ├── SecurityConfig              # permitAll / CORS / CSRF off / stateless
    │   │   │   ├── UserDetailsServiceImpl
    │   │   │   ├── UserPrincipal               # реализация UserDetails
    │   │   │   └── CurrentUser                 # кастомная аннотация @CurrentUser
    │   │   ├── websocket/
    │   │   │   ├── WebSocketConfig             # STOMP endpoint /ws, брокер /topic
    │   │   │   ├── StompAuthChannelInterceptor # JWT-аутентификация STOMP CONNECT
    │   │   │   ├── WebSocketEventListener      # subscribe / disconnect → PresenceService
    │   │   │   ├── BoardEventPublisher         # публикация Spring ApplicationEvent
    │   │   │   ├── BoardDomainEventListener    # @EventListener → SimpMessagingTemplate
    │   │   │   └── events/
    │   │   │       ├── CardCreatedEvent · CardUpdatedEvent · CardMovedEvent · CardDeletedEvent
    │   │   │       ├── ColumnCreatedEvent · ColumnDeletedEvent
    │   │   │       ├── MemberAddedEvent · MemberRemovedEvent
    │   │   │       └── PresenceUpdateEvent
    │   │   ├── exceptions/
    │   │   │   ├── GlobalExceptionHandler      # @RestControllerAdvice → ProblemDetail RFC-9457
    │   │   │   ├── ResourceNotFoundException
    │   │   │   ├── ForbiddenException
    │   │   │   └── ConflictException
    │   │   └── logging/
    │   │       └── RequestLoggingFilter        # HTTP request/response лог
    │   └── resources/
    │       ├── application.yml                 # базовая конфигурация
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       ├── application-demo.yml
    │       ├── logback-spring.xml
    │       └── db/
    │           ├── migration/V1__init.sql       # основная схема БД
    │           └── migration-demo/V2__seed_demo_data.sql
    └── test/
        ├── BaseIntegrationTest.java             # Testcontainers PostgreSQL base
        └── controller/
            ├── AuthControllerTest
            ├── AdminUserControllerTest
            ├── BoardControllerTest
            └── CardControllerTest
        └── service/
            ├── BoardServiceTest
            └── CardServiceTest
```

### REST API

| Метод | Путь | Описание |
|-------|------|----------|
| POST | `/api/auth/login` | Вход (возвращает access + refresh токены) |
| POST | `/api/auth/refresh` | Обновление access-токена |
| POST | `/api/auth/logout` | Отзыв refresh-токена |
| GET  | `/api/auth/me` | Профиль текущего пользователя |
| GET  | `/api/boards` | Список досок пользователя |
| POST | `/api/boards` | Создать доску |
| GET  | `/api/boards/{id}` | Детали доски (с колонками и карточками) |
| PATCH | `/api/boards/{id}` | Обновить доску |
| DELETE | `/api/boards/{id}` | Удалить доску |
| POST | `/api/boards/{id}/members` | Добавить участника |
| DELETE | `/api/boards/{id}/members/{userId}` | Удалить участника |
| GET  | `/api/boards/{id}/activity` | Лента активности доски |
| POST | `/api/boards/{boardId}/columns` | Создать колонку |
| PATCH | `/api/boards/{boardId}/columns/{id}` | Переименовать / WIP-лимит |
| PATCH | `/api/boards/{boardId}/columns/{id}/position` | Переместить колонку |
| DELETE | `/api/boards/{boardId}/columns/{id}` | Удалить колонку |
| GET  | `/api/me/cards` | Карточки, назначенные текущему пользователю |
| POST | `/api/columns/{columnId}/cards` | Создать карточку |
| GET  | `/api/cards/{id}` | Детали карточки |
| PATCH | `/api/cards/{id}` | Обновить карточку |
| PATCH | `/api/cards/{id}/move` | Переместить карточку |
| DELETE | `/api/cards/{id}` | Удалить карточку |
| POST | `/api/cards/{id}/labels/{labelId}` | Добавить метку к карточке |
| DELETE | `/api/cards/{id}/labels/{labelId}` | Убрать метку с карточки |
| POST | `/api/cards/{cardId}/comments` | Добавить комментарий |
| PATCH | `/api/cards/{cardId}/comments/{id}` | Редактировать комментарий |
| DELETE | `/api/cards/{cardId}/comments/{id}` | Удалить комментарий |
| GET  | `/api/boards/{boardId}/labels` | Метки доски |
| POST | `/api/boards/{boardId}/labels` | Создать метку |
| DELETE | `/api/boards/{boardId}/labels/{id}` | Удалить метку |
| POST | `/api/admin/users` | (ADMIN) Создать пользователя |
| GET  | `/api/admin/users` | (ADMIN) Список пользователей |
| DELETE | `/api/admin/users/{id}` | (ADMIN) Удалить пользователя |

### WebSocket (STOMP)

- **Endpoint**: `ws://localhost:8080/ws` (SockJS-совместимый)
- **Аутентификация**: JWT передаётся в заголовке `Authorization` при CONNECT
- **Подписка**: `/topic/boards/{boardId}` — события доски в реальном времени
- **Типы событий** (`BoardEvent.type`): `CARD_CREATED`, `CARD_UPDATED`, `CARD_MOVED`, `CARD_DELETED`, `COLUMN_CREATED`, `COLUMN_DELETED`, `MEMBER_ADDED`, `MEMBER_REMOVED`, `PRESENCE_UPDATE`

### База данных (PostgreSQL, Flyway)

```
users               — профиль, роль (USER / ADMIN)
refresh_tokens      — JWT refresh-токены с флагом revoked
boards              — доски
board_members       — участники доски: роль OWNER / EDITOR / VIEWER
board_columns       — колонки с позицией (float) и WIP-лимитом
cards               — карточки: приоритет, assignee, due_date, optimistic lock (version)
card_labels         — связь карточка ↔ метка
labels              — метки доски: имя + HEX-цвет
comments            — комментарии к карточке
activities          — лента событий: action, target_type, target_id
```

### Безопасность

- Access-токен (JWT, 15 мин) передаётся в заголовке `Authorization: Bearer …`
- Refresh-токен (30 дней) хранится в БД с возможностью отзыва
- Spring Security: stateless, CORS разрешён для `http://localhost:*`
- Роли: `ADMIN` (системная), `OWNER` / `EDITOR` / `VIEWER` (уровень доски)

---

## Клиент (`client/`)

```
client/
├── build.gradle
└── src/main/
    ├── java/ru/diplom/client/
    │   ├── ClientApplication.java      # Application.launch()
    │   ├── Launcher.java               # отдельный класс-точка входа (обход модульной системы JavaFX)
    │   ├── api/
    │   │   ├── ApiClient.java          # HTTP-клиент: HttpClient + ObjectMapper, инъекция токена
    │   │   ├── ApiException.java       # обёртка HTTP-ошибок
    │   │   ├── AuthExpiredException.java  # 401 → автоматический refresh или редирект на login
    │   │   ├── ProblemDetail.java      # десериализация RFC-9457 ответов
    │   │   ├── AuthApi.java
    │   │   ├── BoardApi.java
    │   │   ├── CardApi.java
    │   │   ├── ColumnApi.java
    │   │   ├── CommentApi.java
    │   │   ├── LabelApi.java
    │   │   └── AdminApi.java
    │   ├── config/
    │   │   └── AppConfig.java          # читает client-config.properties
    │   ├── model/                      # DTO (зеркало server/dto)
    │   │   ├── ActivityAction · BoardRole · Priority · UserRole  (enums)
    │   │   ├── activity/   ActivityResponse
    │   │   ├── admin/      CreateUserRequest
    │   │   ├── auth/       LoginRequest · RefreshRequest · AuthResponse · UserResponse
    │   │   ├── board/      CreateBoardRequest · UpdateBoardRequest · AddMemberRequest
    │   │   │               BoardResponse · BoardDetailResponse · BoardMemberResponse
    │   │   ├── card/       CreateCardRequest · UpdateCardRequest · MoveCardRequest
    │   │   │               CardResponse · CardDetailResponse · AssignedCardResponse
    │   │   ├── column/     CreateColumnRequest · UpdateColumnRequest · MoveColumnRequest · ColumnResponse
    │   │   ├── comment/    CreateCommentRequest · UpdateCommentRequest · CommentResponse
    │   │   ├── label/      CreateLabelRequest · LabelResponse
    │   │   └── ws/         BoardEvent
    │   ├── session/
    │   │   ├── Session.java            # хранит токены и текущего пользователя (singleton)
    │   │   └── Services.java           # фабрика / реестр экземпляров *Api (singleton)
    │   ├── ws/
    │   │   └── BoardSocket.java        # STOMP-клиент (Spring + Tyrus), подписка на /topic/boards/{id}
    │   ├── view/                       # JavaFX-контроллеры
    │   │   ├── SceneRouter.java        # переключение сцен (login → boards-list → board → …)
    │   │   ├── LoginController.java    # экран входа
    │   │   ├── BoardsListController.java  # список досок текущего пользователя
    │   │   ├── BoardController.java    # Kanban-доска: колонки + карточки + WS-обновления
    │   │   ├── BoardFormDialog.java    # диалог создания / редактирования доски
    │   │   ├── CardCreateDialog.java   # диалог создания карточки
    │   │   ├── CardDetailController.java  # детали карточки: описание, комментарии, метки
    │   │   ├── ColumnFormDialog.java   # диалог создания / редактирования колонки
    │   │   ├── MembersController.java  # управление участниками доски
    │   │   ├── ActivityController.java # лента активности доски
    │   │   ├── MyCardsController.java  # карточки, назначенные текущему пользователю
    │   │   └── AdminController.java    # панель администратора (только роль ADMIN)
    │   └── util/
    │       ├── Dialogs.java            # хелперы: showError, showConfirm
    │       ├── FxAsync.java            # запуск задачи в фоне + Platform.runLater на UI-поток
    │       └── I18n.java              # загрузка ResourceBundle (messages_ru.properties)
    └── resources/
        ├── client-config.properties    # server.baseUrl=http://localhost:8080
        ├── logback.xml
        └── ru/diplom/client/
            ├── css/app.css
            ├── i18n/messages_ru.properties
            └── view/
                ├── login.fxml
                ├── boards-list.fxml
                ├── board.fxml
                ├── my-cards.fxml
                └── admin.fxml
```

### Экраны (сцены)

| FXML | Контроллер | Назначение |
|------|-----------|-----------|
| `login.fxml` | `LoginController` | Форма входа, вызов `AuthApi.login`, сохранение токенов в `Session` |
| `boards-list.fxml` | `BoardsListController` | Список досок, создание / удаление, переход на доску |
| `board.fxml` | `BoardController` | Kanban-доска: HBox колонок, drag-and-drop карточек, STOMP-подписка |
| `my-cards.fxml` | `MyCardsController` | Все карточки, назначенные пользователю |
| `admin.fxml` | `AdminController` | Управление пользователями (только ADMIN) |

Диалоги (`BoardFormDialog`, `CardCreateDialog`, `CardDetailController`, `ColumnFormDialog`, `MembersController`, `ActivityController`) открываются поверх текущей сцены через `Stage` / `Dialog`.

### Слой API-клиента

`ApiClient` использует Java `HttpClient` (Java 11+). Каждый `*Api`-класс инкапсулирует конкретный ресурс. При получении HTTP 401 выбрасывается `AuthExpiredException`, которое перехватывается в `FxAsync` и инициирует refresh или редирект на логин.

### WebSocket (клиент)

`BoardSocket` создаёт STOMP-сессию через Spring `WebSocketStompClient` с транспортом Tyrus. При открытии доски `BoardController` вызывает `BoardSocket.subscribe(boardId, handler)`. Обработчик разбирает `BoardEvent` и обновляет UI через `Platform.runLater`.

---

## Связи между модулями

```
BoardController
  ├── BoardApi        ──HTTP──►  BoardController (server)
  ├── ColumnApi       ──HTTP──►  ColumnController (server)
  ├── CardApi         ──HTTP──►  CardController (server)
  └── BoardSocket     ─STOMP──►  /topic/boards/{id}
                                   ▲
                          BoardDomainEventListener (server)
                          публикует после каждой мутации
```

---

## Конфигурация и запуск

### Сервер

```bash
# Переменные окружения (опционально, есть дефолты для dev)
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export JWT_SECRET=change-me

# Запуск
./gradlew :server:bootRun
# или с профилем
./gradlew :server:bootRun --args='--spring.profiles.active=dev'
```

- **Порт**: 8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/api-docs
- **Flyway**: миграции применяются автоматически при старте
- **Bootstrap admin**: при первом запуске создаётся пользователь `admin / admin123` (отключается через `ADMIN_BOOTSTRAP_ENABLED=false`)

### Клиент

```bash
./gradlew :client:run
```

- Конфигурация сервера: `client-config.properties` → `server.baseUrl`
- Требует запущенного сервера на `http://localhost:8080`

---

## Тесты (сервер)

Используют **Testcontainers** (PostgreSQL). `BaseIntegrationTest` поднимает контейнер один раз на весь прогон (`@TestcontainersConfiguration`).

```bash
./gradlew :server:test
```

Покрыты: `AuthController`, `AdminUserController`, `BoardController`, `CardController`, `BoardService`, `CardService`.

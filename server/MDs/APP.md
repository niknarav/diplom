# Kanban Board Server — оставшаяся работа

Модели и enum-ы уже созданы. Ниже — всё, что нужно реализовать, в порядке зависимостей: каждый следующий блок опирается на предыдущие.

---

## 1. Flyway-миграции

Пакет: `src/main/resources/db/migration/`

### V1__init.sql

Полная DDL-схема базы данных. Таблицы в порядке создания (с учётом FK):

1. `users` — с индексами на username и email
2. `refresh_tokens` — FK на users, индекс на token
3. `boards` — FK на users (owner)
4. `board_members` — FK на boards и users, unique constraint (board_id, user_id)
5. `board_columns` — FK на boards, индекс на (board_id, position)
6. `labels` — FK на boards, unique constraint (board_id, name)
7. `cards` — FK на board_columns, users (assignee, created_by), индекс на (column_id, position)
8. `card_labels` — join-таблица, FK на cards и labels, PK на (card_id, label_id)
9. `comments` — FK на cards и users, индекс на (card_id, created_at)
10. `activities` — FK на boards и users, индекс на (board_id, created_at)

Все UUID-поля — тип `uuid`. Все Instant-поля — тип `timestamptz`. enum-поля — `varchar`. position — `double precision`.

### V2__seed_demo_data.sql

Тестовые данные для демонстрации (под профиль demo):
- 2 пользователя: demo1@test.com / demo123, demo2@test.com / demo123 (пароли — BCrypt-хеши)
- 1 доска «Демо-проект» с обоими пользователями
- 3 колонки: To Do, In Progress, Done
- 5–7 карточек с разными приоритетами, метками, комментариями

---

## 2. Конфигурация приложения

### application.yml

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/kanban
    username: ${DB_USERNAME:kanban}
    password: ${DB_PASSWORD:kanban}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
    properties:
      hibernate:
        default_schema: public
  flyway:
    enabled: true
  threads:
    virtual:
      enabled: true

jwt:
  secret: ${JWT_SECRET:my-super-secret-key-for-development-only-change-in-production}
  access-expiration: 900000       # 15 минут в мс
  refresh-expiration: 2592000000  # 30 дней в мс

server:
  port: 8080

springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
```

### application-dev.yml

Переопределение для локальной разработки: включён SQL-лог, уровень DEBUG.

### application-prod.yml

Все чувствительные значения из environment variables. Логирование — INFO. Swagger отключён.

---

## 3. Repository-интерфейсы

Пакет: `ru.diplom.server.repositories`

Каждый репозиторий — отдельный файл, наследует `JpaRepository<Entity, UUID>`.

### UserRepository
- `Optional<UserEntity> findByUsername(String username)`
- `Optional<UserEntity> findByEmail(String email)`
- `boolean existsByUsername(String username)`
- `boolean existsByEmail(String email)`

### RefreshTokenRepository
- `Optional<RefreshTokenEntity> findByToken(String token)`
- `void deleteByUser(UserEntity user)`
- `void deleteAllByExpiresAtBeforeOrRevokedTrue(Instant now)` — для очистки просроченных

### BoardRepository
- `List<BoardEntity> findAllByMembersUserIdOrderByCreatedAtDesc(UUID userId)` — доски, где пользователь является участником
- `@EntityGraph(attributePaths = {"members", "members.user", "columns", "columns.cards"})` — метод для загрузки полной доски с колонками и карточками:
  `Optional<BoardEntity> findWithDetailsById(UUID id)`

### BoardMemberRepository
- `Optional<BoardMemberEntity> findByBoardIdAndUserId(UUID boardId, UUID userId)`
- `boolean existsByBoardIdAndUserId(UUID boardId, UUID userId)`
- `List<BoardMemberEntity> findAllByBoardId(UUID boardId)`

### BoardColumnRepository
- `List<BoardColumnEntity> findAllByBoardIdOrderByPositionAsc(UUID boardId)`
- `Optional<Double> findMaxPositionByBoardId(UUID boardId)` — через `@Query("SELECT MAX(c.position) FROM BoardColumnEntity c WHERE c.board.id = :boardId")`

### CardRepository
- `List<CardEntity> findAllByColumnIdOrderByPositionAsc(UUID columnId)`
- `Optional<Double> findMaxPositionByColumnId(UUID columnId)` — аналогично через @Query

### LabelRepository
- `List<LabelEntity> findAllByBoardId(UUID boardId)`
- `boolean existsByBoardIdAndName(UUID boardId, String name)`

### CommentRepository
- `List<CommentEntity> findAllByCardIdOrderByCreatedAtAsc(UUID cardId)`

### ActivityRepository
- `List<ActivityEntity> findTop50ByBoardIdOrderByCreatedAtDesc(UUID boardId)`

---

## 4. DTO (records)

Пакет: `ru.diplom.server.dto`

Подпакеты по модулям: `auth`, `board`, `column`, `card`, `label`, `comment`, `activity`, `websocket`.

Все DTO — Java records. На Request-DTO — Jakarta Validation аннотации (@NotBlank, @Size, @Email и т.д.).

### auth

**RegisterRequest**
- username: @NotBlank @Size(min=3, max=30)
- email: @NotBlank @Email
- password: @NotBlank @Size(min=6, max=100)
- displayName: @NotBlank @Size(min=1, max=50)

**LoginRequest**
- username: @NotBlank
- password: @NotBlank

**AuthResponse**
- accessToken: String
- refreshToken: String
- user: UserResponse

**RefreshRequest**
- refreshToken: @NotBlank

**UserResponse**
- id: UUID
- username: String
- email: String
- displayName: String
- avatarUrl: String
- role: UserRole
- createdAt: Instant

### board

**CreateBoardRequest**
- name: @NotBlank @Size(min=1, max=100)
- description: @Size(max=500) nullable

**UpdateBoardRequest**
- name: @Size(min=1, max=100) nullable
- description: @Size(max=500) nullable

**BoardResponse**
- id: UUID
- name: String
- description: String
- owner: UserResponse
- createdAt: Instant
- updatedAt: Instant
- members: List<BoardMemberResponse>

**BoardDetailResponse** (расширенный — с колонками и карточками)
- id: UUID
- name: String
- description: String
- owner: UserResponse
- createdAt: Instant
- updatedAt: Instant
- members: List<BoardMemberResponse>
- columns: List<ColumnResponse>

**BoardMemberResponse**
- id: UUID
- user: UserResponse
- role: BoardRole
- joinedAt: Instant

**AddMemberRequest**
- email: @NotBlank @Email
- role: @NotNull BoardRole (только EDITOR или VIEWER, не OWNER)

### column

**CreateColumnRequest**
- name: @NotBlank @Size(min=1, max=50)
- wipLimit: Integer nullable

**UpdateColumnRequest**
- name: @Size(min=1, max=50) nullable
- wipLimit: Integer nullable

**MoveColumnRequest**
- targetPosition: double

**ColumnResponse**
- id: UUID
- name: String
- position: double
- wipLimit: Integer
- createdAt: Instant
- cards: List<CardResponse>

### card

**CreateCardRequest**
- title: @NotBlank @Size(min=1, max=200)
- description: @Size(max=5000) nullable
- priority: Priority nullable (default MEDIUM на сервере)
- dueDate: LocalDate nullable
- assigneeId: UUID nullable

**UpdateCardRequest**
- title: @Size(min=1, max=200) nullable
- description: @Size(max=5000) nullable
- priority: Priority nullable
- dueDate: LocalDate nullable
- assigneeId: UUID nullable
- version: @NotNull Long (для оптимистической блокировки — клиент шлёт текущую версию)

**MoveCardRequest**
- targetColumnId: @NotNull UUID
- targetPosition: double

**CardResponse**
- id: UUID
- title: String
- description: String
- position: double
- priority: Priority
- dueDate: LocalDate
- assignee: UserResponse (nullable)
- createdBy: UserResponse
- createdAt: Instant
- updatedAt: Instant
- version: Long
- labels: List<LabelResponse>
- commentCount: int

**CardDetailResponse** (с комментариями)
- все поля CardResponse
- comments: List<CommentResponse>

### label

**CreateLabelRequest**
- name: @NotBlank @Size(min=1, max=30)
- color: @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")

**LabelResponse**
- id: UUID
- name: String
- color: String

### comment

**CreateCommentRequest**
- text: @NotBlank @Size(min=1, max=2000)

**UpdateCommentRequest**
- text: @NotBlank @Size(min=1, max=2000)

**CommentResponse**
- id: UUID
- author: UserResponse
- text: String
- createdAt: Instant
- editedAt: Instant (nullable)

### activity

**ActivityResponse**
- id: UUID
- user: UserResponse
- action: ActivityAction
- targetType: String
- targetId: UUID
- details: String
- createdAt: Instant

### websocket

**BoardEvent** (общий формат WebSocket-события)
- type: String (например "CARD_MOVED", "CARD_CREATED", "PRESENCE_UPDATE")
- boardId: UUID
- userId: UUID
- payload: Object (JSON, содержимое зависит от type)
- timestamp: Instant

---

## 5. MapStruct-мапперы

Пакет: `ru.diplom.server.mappers`

Каждый маппер — отдельный интерфейс с `@Mapper(componentModel = "spring")`.

### UserMapper
- `UserResponse toResponse(UserEntity entity)`

### BoardMapper
- `BoardResponse toResponse(BoardEntity entity)`
- `BoardDetailResponse toDetailResponse(BoardEntity entity)` — с колонками и карточками
- `BoardMemberResponse toMemberResponse(BoardMemberEntity entity)`

### BoardColumnMapper
- `ColumnResponse toResponse(BoardColumnEntity entity)` — с вложенными CardResponse

### CardMapper
- `CardResponse toResponse(CardEntity entity)` — commentCount маппить через `@Mapping(expression = "java(entity.getComments() != null ? entity.getComments().size() : 0)", target = "commentCount")`
- `CardDetailResponse toDetailResponse(CardEntity entity)` — с комментариями

### LabelMapper
- `LabelResponse toResponse(LabelEntity entity)`

### CommentMapper
- `CommentResponse toResponse(CommentEntity entity)`

### ActivityMapper
- `ActivityResponse toResponse(ActivityEntity entity)`

---

## 6. Сервисный слой

Пакет: `ru.diplom.server.services`

Каждый сервис — отдельный класс с `@Service` и `@Transactional` на уровне класса (readOnly = true по умолчанию), `@Transactional` без readOnly на мутирующих методах.

### AuthService
- `register(RegisterRequest)` → AuthResponse
    - Проверить уникальность username и email
    - Хешировать пароль через BCrypt
    - Создать UserEntity, сохранить
    - Сгенерировать access + refresh токены
- `login(LoginRequest)` → AuthResponse
    - Найти пользователя по username
    - Проверить пароль
    - Сгенерировать токены, сохранить refresh в БД
- `refresh(RefreshRequest)` → AuthResponse
    - Найти refresh-токен в БД
    - Проверить не истёк и не отозван
    - Отозвать старый refresh, создать новый (token rotation)
    - Выдать новый access + refresh
- `logout(String refreshToken)` → void
    - Найти и отозвать refresh-токен

### JwtService
- `generateAccessToken(UserEntity user)` → String
- `generateRefreshToken()` → String (случайный UUID)
- `extractUsername(String token)` → String
- `isTokenValid(String token)` → boolean
- Claims: sub = username, userId = UUID, role = UserRole, iat, exp

### BoardService
- `getUserBoards(UUID userId)` → List<BoardResponse>
- `getBoardDetail(UUID boardId, UUID userId)` → BoardDetailResponse
    - Проверить, что userId — член доски
- `createBoard(CreateBoardRequest, UUID userId)` → BoardResponse
    - Создать доску, автоматически добавить создателя как OWNER в BoardMember
    - Создать 3 дефолтные колонки: "To Do" (pos 1.0), "In Progress" (pos 2.0), "Done" (pos 3.0)
- `updateBoard(UUID boardId, UpdateBoardRequest, UUID userId)` → BoardResponse
    - Проверить роль: OWNER или EDITOR
- `deleteBoard(UUID boardId, UUID userId)` → void
    - Проверить роль: только OWNER
- `addMember(UUID boardId, AddMemberRequest, UUID userId)` → BoardMemberResponse
    - Проверить роль: только OWNER
    - Найти пользователя по email, добавить в доску
- `removeMember(UUID boardId, UUID targetUserId, UUID userId)` → void
    - Проверить роль: только OWNER
    - Нельзя удалить самого OWNER

Вспомогательный приватный метод: `checkMembership(UUID boardId, UUID userId, BoardRole... allowedRoles)` — бросает AccessDeniedException если пользователь не имеет нужной роли.

### BoardColumnService
- `createColumn(UUID boardId, CreateColumnRequest, UUID userId)` → ColumnResponse
    - Проверить роль: OWNER или EDITOR
    - Position = maxPosition + 1.0 (или 1.0 если колонок нет)
- `updateColumn(UUID columnId, UpdateColumnRequest, UUID userId)` → ColumnResponse
- `moveColumn(UUID columnId, MoveColumnRequest, UUID userId)` → ColumnResponse
- `deleteColumn(UUID columnId, UUID userId)` → void
    - Проверить, что в колонке нет карточек (или перенести их? — решить: проще запретить удаление непустой колонки)

### CardService
- `createCard(UUID columnId, CreateCardRequest, UUID userId)` → CardResponse
    - Position = maxPosition + 1.0 в целевой колонке
- `getCardDetail(UUID cardId, UUID userId)` → CardDetailResponse
    - Проверить членство в доске через card → column → board
- `updateCard(UUID cardId, UpdateCardRequest, UUID userId)` → CardResponse
    - Проверить version для оптимистической блокировки
    - При OptimisticLockException → бросить кастомное исключение ConflictException (HTTP 409)
- `moveCard(UUID cardId, MoveCardRequest, UUID userId)` → CardResponse
    - Обновить column и position
- `deleteCard(UUID cardId, UUID userId)` → void
- `addLabel(UUID cardId, UUID labelId, UUID userId)` → CardResponse
- `removeLabel(UUID cardId, UUID labelId, UUID userId)` → CardResponse

### CommentService
- `addComment(UUID cardId, CreateCommentRequest, UUID userId)` → CommentResponse
- `updateComment(UUID commentId, UpdateCommentRequest, UUID userId)` → CommentResponse
    - Только автор может редактировать
    - Установить editedAt
- `deleteComment(UUID commentId, UUID userId)` → void
    - Автор или OWNER доски

### LabelService
- `getBoardLabels(UUID boardId, UUID userId)` → List<LabelResponse>
- `createLabel(UUID boardId, CreateLabelRequest, UUID userId)` → LabelResponse
- `deleteLabel(UUID labelId, UUID userId)` → void

### ActivityService
- `logActivity(UUID boardId, UUID userId, ActivityAction action, String targetType, UUID targetId, String details)` → void
    - Вызывается из других сервисов после успешных операций
- `getBoardActivity(UUID boardId, UUID userId, int limit)` → List<ActivityResponse>

### PresenceService
- `userJoined(UUID boardId, UUID userId)` → void
- `userLeft(UUID boardId, UUID userId)` → void
- `getOnlineUsers(UUID boardId)` → Set<UUID>
- Хранить в `ConcurrentHashMap<UUID, Set<UUID>>` (boardId → set of userIds)

---

## 7. Security

Пакет: `ru.diplom.server.security`

### JwtAuthenticationFilter extends OncePerRequestFilter
- Извлечь токен из заголовка `Authorization: Bearer <token>`
- Валидировать через JwtService
- Создать `UsernamePasswordAuthenticationToken` и установить в `SecurityContextHolder`
- Добавить userId и requestId в MDC для логирования

### UserDetailsServiceImpl implements UserDetailsService
- Загрузить UserEntity по username
- Вернуть `UserDetails` с ролью из UserRole

### SecurityConfig
- `@Bean SecurityFilterChain`
- CSRF отключен (stateless)
- CORS: разрешить `http://localhost:*` и все origins для десктопного клиента
- Session management: STATELESS
- Публичные эндпоинты: `/api/auth/**`, `/swagger-ui/**`, `/api-docs/**`, `/ws/**`
- Все остальные — authenticated
- Добавить JwtAuthenticationFilter перед UsernamePasswordAuthenticationFilter

### CurrentUser — утилита для получения текущего пользователя
- Статический метод или `@AuthenticationPrincipal` кастомная аннотация
- Извлекает UUID текущего пользователя из SecurityContext

---

## 8. WebSocket

Пакет: `ru.diplom.server.websocket`

### WebSocketConfig implements WebSocketMessageBrokerConfigurer
- Эндпоинт: `/ws` с `setAllowedOriginPatterns("*")`
- Simple broker: `/topic`
- Application destination prefix: `/app`

### StompAuthChannelInterceptor implements ChannelInterceptor
- На CONNECT: извлечь JWT из заголовка `Authorization` в STOMP headers
- Валидировать токен, установить Authentication в accessor

### WebSocketEventListener
- `@EventListener(SessionSubscribeEvent)` — отследить подписку на `/topic/boards/{boardId}`, вызвать PresenceService.userJoined
- `@EventListener(SessionDisconnectEvent)` — вызвать PresenceService.userLeft

### BoardEventPublisher
- Внедрить `SimpMessagingTemplate`
- Метод: `publishEvent(UUID boardId, BoardEvent event)` → шлёт в `/topic/boards/{boardId}`
- Вызывается из сервисов через `@TransactionalEventListener(phase = AFTER_COMMIT)`:
    - Создать Spring Application Event (например `CardMovedApplicationEvent`)
    - Listener ловит его после коммита и вызывает `BoardEventPublisher.publishEvent()`

Доменные события (наследуют ApplicationEvent):
- CardCreatedEvent
- CardMovedEvent
- CardUpdatedEvent
- CardDeletedEvent
- ColumnCreatedEvent
- ColumnDeletedEvent
- MemberAddedEvent
- MemberRemovedEvent
- PresenceUpdateEvent

---

## 9. Контроллеры (REST API)

Пакет: `ru.diplom.server.controllers`

На каждом контроллере: `@RestController`, `@RequestMapping`, `@Tag` (OpenAPI).
На каждом методе: `@Operation`, `@ApiResponse`.
Все Request DTO валидируются через `@Valid`.
UUID текущего пользователя извлекается из SecurityContext.

### AuthController — `/api/auth`
- `POST /register` → 201 Created, body: AuthResponse
- `POST /login` → 200 OK, body: AuthResponse
- `POST /refresh` → 200 OK, body: AuthResponse
- `POST /logout` → 204 No Content
- `GET /me` → 200 OK, body: UserResponse

### BoardController — `/api/boards`
- `GET /` → 200, body: List<BoardResponse>
- `POST /` → 201, body: BoardResponse
- `GET /{id}` → 200, body: BoardDetailResponse
- `PATCH /{id}` → 200, body: BoardResponse
- `DELETE /{id}` → 204
- `POST /{id}/members` → 201, body: BoardMemberResponse
- `DELETE /{id}/members/{userId}` → 204
- `GET /{id}/activity?limit=50` → 200, body: List<ActivityResponse>

### ColumnController — `/api/boards/{boardId}/columns`
- `POST /` → 201, body: ColumnResponse
- `PATCH /{id}` → 200, body: ColumnResponse
- `PATCH /{id}/position` → 200, body: ColumnResponse
- `DELETE /{id}` → 204

### CardController — `/api/columns/{columnId}/cards` + `/api/cards`
- `POST /api/columns/{columnId}/cards` → 201, body: CardResponse
- `GET /api/cards/{id}` → 200, body: CardDetailResponse
- `PATCH /api/cards/{id}` → 200, body: CardResponse
- `PATCH /api/cards/{id}/move` → 200, body: CardResponse
- `DELETE /api/cards/{id}` → 204
- `POST /api/cards/{id}/labels/{labelId}` → 200, body: CardResponse
- `DELETE /api/cards/{id}/labels/{labelId}` → 200, body: CardResponse

### CommentController — `/api/cards/{cardId}/comments`
- `POST /` → 201, body: CommentResponse
- `PATCH /{id}` → 200, body: CommentResponse
- `DELETE /{id}` → 204

### LabelController — `/api/boards/{boardId}/labels`
- `GET /` → 200, body: List<LabelResponse>
- `POST /` → 201, body: LabelResponse
- `DELETE /{id}` → 204

---

## 10. Обработка ошибок

Пакет: `ru.diplom.server.exceptions`

### Кастомные исключения
- `ResourceNotFoundException extends RuntimeException` — 404
- `ConflictException extends RuntimeException` — 409 (оптимистическая блокировка, дубликаты)
- `ForbiddenException extends RuntimeException` — 403 (нет роли на доске)

### GlobalExceptionHandler — `@RestControllerAdvice`

Возвращает `ProblemDetail` (RFC 7807) для всех ошибок:
- `ResourceNotFoundException` → 404
- `ConflictException` → 409
- `ForbiddenException` → 403
- `MethodArgumentNotValidException` → 400 с деталями по полям
- `OptimisticLockingFailureException` → 409
- `AccessDeniedException` → 403
- `AuthenticationException` → 401
- `Exception` (fallback) → 500

---

## 11. Логирование

### RequestLoggingFilter extends OncePerRequestFilter
- Генерировать requestId (UUID короткий, 8 символов)
- Добавить в MDC: requestId, userId (из SecurityContext если есть)
- Логировать: метод, URI, статус, время выполнения
- Очистить MDC после запроса

### logback-spring.xml
- Формат: `%d{HH:mm:ss.SSS} [%thread] [%X{requestId}] [%X{userId}] %-5level %logger{36} - %msg%n`
- Профиль dev: уровень DEBUG, SQL-запросы видны
- Профиль prod: уровень INFO, SQL скрыт

---

## 12. Docker

### Dockerfile (multi-stage)
```
Stage 1: gradle build (или maven)
Stage 2: eclipse-temurin:21-jre-alpine + COPY jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### docker-compose.yml
- Сервис `postgres`: image postgres:16-alpine, volume для данных, healthcheck
- Сервис `app`: build ., зависит от postgres, env переменные (DB_USERNAME, DB_PASSWORD, JWT_SECRET)
- Сеть: bridge
- Порты: 8080:8080 (app), 5432:5432 (postgres, только для dev)

### docker-compose.override.yml (dev)
- Postgres порт проброшен наружу
- App с профилем dev

---

## 13. Тесты

Пакет: `ru.diplom.server`

### Базовый класс для интеграционных тестов
- `@SpringBootTest(webEnvironment = RANDOM_PORT)`
- `@Testcontainers` с PostgreSQL контейнером
- `@DynamicPropertySource` для подключения к контейнеру
- Утилитный метод: создать пользователя и получить JWT для тестов

### AuthControllerTest
- Успешная регистрация → 201, токены в ответе
- Дубликат username → 409
- Дубликат email → 409
- Успешный логин → 200
- Неверный пароль → 401
- Refresh → 200, новые токены
- Запрос без токена на защищённый эндпоинт → 401

### BoardControllerTest
- Создание доски → 201, создатель = OWNER
- Получение своих досок → 200, список
- Получение чужой доски → 403
- Добавление участника → 201
- Удаление доски не-OWNER → 403

### CardControllerTest
- Создание карточки → 201
- Перемещение карточки → 200, новая колонка и позиция
- Конфликт версий при обновлении → 409
- Удаление карточки → 204

### BoardServiceTest (unit, Mockito)
- createBoard — проверить, что создаётся BoardMember с ролью OWNER
- createBoard — проверить, что создаются 3 дефолтные колонки
- checkMembership — бросает ForbiddenException для чужого пользователя
- addMember — бросает ConflictException если уже участник

### CardServiceTest (unit, Mockito)
- moveCard — проверить обновление column и position
- updateCard — проверить OptimisticLockException → ConflictException
- createCard — позиция = max + 1.0

---

## 14. README.md

На русском языке. Разделы:

### Описание проекта
Клиент-серверное приложение «Kanban Board» для командного управления задачами. Сервер на Java 21 / Spring Boot, клиент на JavaFX. Real-time синхронизация через WebSocket/STOMP.

### Технологический стек
Таблица: технология → зачем используется

### Архитектура
- Клиент-серверная, REST API + WebSocket
- Package-by-feature структура серверной части
- Слои: Controller → Service → Repository

### Архитектурные решения (для защиты)
- **Package-by-feature vs package-by-layer**: модули группируются по доменным сущностям (auth, board, card), а не по техническим слоям (controllers, services). Это улучшает cohesion и упрощает навигацию при росте проекта.
- **UUID vs Long для ID**: UUID позволяет генерировать ID на клиенте до отправки на сервер, исключает коллизии при merge данных из нескольких источников, безопаснее в URL (нельзя перебрать).
- **Fractional indexing для позиций**: позиции карточек и колонок хранятся как double. При вставке между элементами новая позиция = среднее соседних. Периодическая ребалансировка предотвращает потерю точности. Это избавляет от перезаписи позиций всех элементов при каждом drag-n-drop.
- **@TransactionalEventListener(AFTER_COMMIT)**: WebSocket-события рассылаются только после успешного коммита транзакции. Если транзакция откатилась — клиенты не получают некорректных обновлений.
- **Refresh token rotation**: при каждом refresh старый токен отзывается и выдаётся новый. Если украденный токен попытаются использовать после rotation — сервер обнаружит повторное использование и отзовёт всю цепочку.
- **Виртуальные потоки Java 21**: включены одной строкой конфигурации, позволяют серверу обрабатывать тысячи одновременных подключений без перехода на реактивный стек.
- **Оптимистическая блокировка на Card**: поле version автоматически инкрементируется при каждом обновлении. Если два пользователя одновременно редактируют карточку, второй получает HTTP 409 и актуальную версию.

### Запуск
```bash
# Docker Compose (рекомендуемый)
docker compose up -d

# Локально
./gradlew bootRun --args='--spring.profiles.active=dev'
```

### API-документация
После запуска доступна по адресу: `http://localhost:8080/swagger-ui.html`

### Структура проекта
Дерево файлов с кратким описанием каждого пакета.
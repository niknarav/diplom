# Kanban Client — план реализации

Документ-якорь. Если диалог с Claude обрывается (кончился контекст/токены),
откройте этот файл и начните новый диалог фразой:
> «Продолжи по PLAN.md из /Users/aleksanderniknarav/IdeaProjects/diplom/client».
> Сначала прочитай PLAN.md целиком, затем дочитай раздел «Текущий статус»
> и продолжи с первой невыполненной задачи.

---

## 1. Контекст проекта

- Корень: `/Users/aleksanderniknarav/IdeaProjects/diplom`
- Сервер: `diplom/server` — Spring Boot 4.0.5, Java 21, PostgreSQL, JWT,
  WebSocket/STOMP. Эндпоинты — `/api/**`, STOMP — `/ws` (с SockJS),
  топик обновлений доски — `/topic/boards/{boardId}`.
- Клиент (этот проект): `diplom/client` — JavaFX 21, многооконный desktop,
  многопользовательский. К одному серверу подключается много клиентов.

### Решения, согласованные с пользователем
1. Адрес сервера хранится в файле конфигурации клиента
   (`~/.kanban-client/config.properties`, дефолт — `http://localhost:8080`).
   На экране логина показываем его только read-only,
   **меняется правкой файла**, не через UI.
2. Язык интерфейса — **русский**.
3. Перемещение карточек — **настоящий drag-and-drop** (JavaFX DnD API).
4. **Самостоятельная регистрация отключена.** Учётные записи создаёт
   только администратор (роль `ADMIN`) через админ-экран клиента.
   На стороне сервера: эндпоинт `POST /api/auth/register` должен быть
   защищён — доступен только `ADMIN`, либо (предпочтительно) вынесен в
   отдельный `POST /api/admin/users`. См. «Изменения на сервере».

---

## 2. Стек клиента

- Gradle Kotlin-less (Groovy DSL, чтобы совпадало с сервером), Java 21
- Плагин `org.openjfx.javafxplugin` 0.1.0, JavaFX 21
- HTTP: `java.net.http.HttpClient` (JDK)
- JSON: Jackson (`jackson-databind`, `jackson-datatype-jsr310`)
- STOMP/WebSocket: `org.springframework:spring-messaging` +
  `org.springframework:spring-websocket` + `jakarta.websocket:jakarta.websocket-api`
  + реализация `org.glassfish.tyrus:tyrus-standalone-client` (WebSocket клиент
  без SockJS — подключаемся напрямую к `ws://host/ws/websocket`
  работать не будет: сервер использует `withSockJS()` и поверх простого
  WebSocket без SockJS фолбэка может не принимать соединение.
  **ДЕЙСТВИЕ**: убедиться, что в `WebSocketConfig.registerStompEndpoints`
  есть *дополнительный* `addEndpoint("/ws")` без SockJS, либо
  использовать SockJS-клиент. Я планирую добавить в сервер второй
  endpoint без SockJS: `registry.addEndpoint("/ws")` рядом с `.withSockJS()`,
  это допустимо — и клиент подключается через plain STOMP).
- Lombok не используется (клиент должен быть простым, без доп. процессоров).
- Тестов на клиенте в MVP — нет.

---

## 3. Структура каталогов

```
diplom/client/
├─ PLAN.md                          (этот файл)
├─ README.md                        (инструкция запуска)
├─ build.gradle
├─ settings.gradle
├─ gradle.properties
├─ gradlew, gradlew.bat, gradle/wrapper/...
└─ src/main/
   ├─ java/ru/diplom/client/
   │   ├─ ClientApplication.java        (точка входа JavaFX)
   │   ├─ config/
   │   │   └─ AppConfig.java            (загрузка config.properties)
   │   ├─ api/
   │   │   ├─ ApiClient.java            (обёртка над HttpClient, JWT, авто-refresh)
   │   │   ├─ ApiException.java
   │   │   ├─ AuthApi.java
   │   │   ├─ BoardApi.java
   │   │   ├─ ColumnApi.java
   │   │   ├─ CardApi.java
   │   │   ├─ CommentApi.java
   │   │   ├─ LabelApi.java
   │   │   ├─ ActivityApi.java
   │   │   └─ AdminApi.java             (создание пользователей)
   │   ├─ ws/
   │   │   ├─ BoardSocket.java          (STOMP-клиент, подписка /topic/boards/{id})
   │   │   └─ BoardEventHandler.java    (диспетчер событий → ViewModel)
   │   ├─ model/                         (record-DTO, зеркалируют серверные)
   │   │   ├─ auth/...
   │   │   ├─ board/...
   │   │   ├─ column/...
   │   │   ├─ card/...
   │   │   ├─ comment/...
   │   │   ├─ label/...
   │   │   ├─ activity/...
   │   │   └─ ws/BoardEvent.java
   │   ├─ session/
   │   │   ├─ Session.java              (current user, access/refresh токены)
   │   │   └─ TokenStore.java           (в памяти; опционально файл)
   │   ├─ viewmodel/
   │   │   ├─ BoardsListViewModel.java
   │   │   ├─ BoardViewModel.java       (observable model доски)
   │   │   ├─ CardDetailViewModel.java
   │   │   └─ AdminViewModel.java
   │   ├─ view/
   │   │   ├─ MainController.java        (router сцен)
   │   │   ├─ LoginController.java
   │   │   ├─ BoardsListController.java
   │   │   ├─ BoardController.java
   │   │   ├─ CardDetailController.java
   │   │   ├─ AdminController.java
   │   │   └─ SettingsController.java    (отображает путь к config.properties)
   │   └─ util/
   │       ├─ Dialogs.java               (ошибки, подтверждения)
   │       ├─ I18n.java                  (messages_ru.properties)
   │       └─ FxAsync.java               (helpers Platform.runLater/Task)
   └─ resources/
       ├─ ru/diplom/client/view/
       │   ├─ login.fxml
       │   ├─ boards-list.fxml
       │   ├─ board.fxml
       │   ├─ card-detail.fxml
       │   ├─ admin.fxml
       │   └─ settings.fxml
       ├─ ru/diplom/client/css/app.css
       ├─ ru/diplom/client/i18n/messages_ru.properties
       └─ logback.xml
```

---

## 4. Эндпоинты, которые покрывает клиент

(строго из уже существующего сервера; смотреть файлы в
`diplom/server/src/main/java/ru/diplom/server/controllers` и `dto`)

### Auth (`/api/auth`)
- `POST /login`        → `AuthResponse(accessToken, refreshToken, user)`
- `POST /refresh`      → то же, принимает `{refreshToken}`
- `POST /logout`       (204)
- `GET  /me`           → `UserResponse`
- `POST /register`     ← **должен быть защищён ролью ADMIN**

### Boards (`/api/boards`)
- `GET    /`                          → `List<BoardResponse>`
- `POST   /`                          → `BoardResponse` (CreateBoardRequest)
- `GET    /{id}`                      → `BoardDetailResponse`
- `PATCH  /{id}`                      → `BoardResponse`
- `DELETE /{id}`
- `POST   /{id}/members`              (AddMemberRequest: email, role)
- `DELETE /{id}/members/{userId}`
- `GET    /{id}/activity?limit=50`    → `List<ActivityResponse>`

### Columns (`/api/boards/{boardId}/columns`)
- `POST   /`                          (CreateColumnRequest)
- `PATCH  /{id}`                      (UpdateColumnRequest)
- `PATCH  /{id}/position`             (MoveColumnRequest)
- `DELETE /{id}`

### Cards
- `POST   /api/columns/{columnId}/cards`   (CreateCardRequest)
- `GET    /api/cards/{id}`                 → `CardDetailResponse`
- `PATCH  /api/cards/{id}`                 (UpdateCardRequest, требует `version`)
- `PATCH  /api/cards/{id}/move`            (MoveCardRequest: targetColumnId, targetPosition)
- `DELETE /api/cards/{id}`
- `POST   /api/cards/{id}/labels/{labelId}`
- `DELETE /api/cards/{id}/labels/{labelId}`

### Comments (`/api/cards/{cardId}/comments`)
- `POST   /`, `PATCH /{id}`, `DELETE /{id}`

### Labels (`/api/boards/{boardId}/labels`)
- `GET /`, `POST /`, `DELETE /{id}`

### WebSocket
- Подключение: `GET /ws` (SockJS) или `/ws/websocket` (plain)
  с заголовком `Authorization: Bearer <accessToken>` через STOMP CONNECT
  (сервер читает токен в `StompAuthChannelInterceptor`).
- Подписка: `/topic/boards/{boardId}`
- Формат события: `BoardEvent(type, boardId, userId, payload, timestamp)`
- Типы `type`: `CARD_CREATED`, `CARD_UPDATED`, `CARD_MOVED`, `CARD_DELETED`,
  `COLUMN_CREATED`, `COLUMN_DELETED`, `MEMBER_ADDED`, `MEMBER_REMOVED`,
  `PRESENCE_UPDATE` (есть событие `PresenceUpdateEvent` — в MVP
  можем игнорировать).

`payload` для `CARD_*` кроме DELETE — `CardResponse`; для `CARD_DELETED` — UUID.
Для `COLUMN_*` аналогично. Для членов — `BoardMemberResponse` / UUID.

---

## 5. Изменения на сервере (необходимые)

### 5.1. Защитить регистрацию
В `SecurityConfig.securityFilterChain`:
```java
.requestMatchers("/api/auth/login", "/api/auth/refresh",
                 "/api/auth/logout").permitAll()
.requestMatchers("/api/auth/register").hasRole("ADMIN")
```
и добавить `GET /api/auth/me` в `.authenticated()`.
Одновременно в `JwtAuthenticationFilter` убедиться, что роли
пользователя попадают в `UserPrincipal.getAuthorities()` как
`ROLE_ADMIN`/`ROLE_USER`.

Альтернатива (чище): создать `AdminUserController` с `/api/admin/users`
(`POST` — создать, `GET` — список, `DELETE /{id}` — удалить)
под `@PreAuthorize("hasRole('ADMIN')")`, а `AuthController.register`
вообще убрать. Предпочитаем этот вариант, но для MVP допустимо
ограничиться защитой существующего `/register`.

### 5.2. Bootstrap первого админа
Т.к. регистрация закрыта, нужен способ создать первого ADMIN.
Варианты:
- Flyway-миграция с seed пользователем `admin/admin123` (bcrypt).
  В `application-dev.yml` это приемлемо, для prod — задокументировать
  как «смените пароль».
- Либо свойство `app.bootstrap.admin.username/password/email` и
  `CommandLineRunner`, создающий админа при старте, если его нет.

Реализуем второй вариант: чище и настраиваемо через env.

### 5.3. WebSocket без SockJS (опционально)
Чтобы клиенту не тащить SockJS, в `WebSocketConfig`:
```java
registry.addEndpoint("/ws").setAllowedOriginPatterns("*");          // plain STOMP
registry.addEndpoint("/ws-sockjs").setAllowedOriginPatterns("*").withSockJS();
```
(оба варианта доступны). Клиент подключается к `/ws`.

**Эти изменения на сервере — часть этого же задания**, т.к. без них
клиент не сможет ни залогиниться под админом, ни подключиться к STOMP.

---

## 6. Разбиение на этапы

Этап 0. **Скаффолд**
- [ ] `diplom/client/build.gradle`, `settings.gradle`, Gradle wrapper
- [ ] `ClientApplication`, пустое окно, проверка `./gradlew run`
- [ ] `AppConfig` читает `~/.kanban-client/config.properties`, создаёт дефолт
- [ ] `i18n/messages_ru.properties`
- [ ] Логирование logback

Этап 1. **Аутентификация**
- [ ] `ApiClient` с поддержкой Authorization + авто-refresh при 401
- [ ] `AuthApi.login/me/refresh/logout`
- [ ] `LoginController` + `login.fxml` (поля: username, password;
      подпись с адресом сервера; кнопка «Войти»; ссылка «Нет аккаунта?
      Обратитесь к администратору» — пассивная)
- [ ] `Session` хранит user + токены (в памяти)
- [ ] Переход на список досок после логина

Этап 2. **Список досок**
- [ ] `BoardApi.getBoards/create/update/delete`
- [ ] `BoardsListController` + `boards-list.fxml`
- [ ] Диалог создания/переименования доски
- [ ] Кнопка «Выйти» → logout + возврат на логин
- [ ] Если `session.user.role == ADMIN` — кнопка «Админ-панель»

Этап 3. **Доска: отображение**
- [ ] `BoardApi.getDetail`, `LabelApi.getLabels`
- [ ] `BoardViewModel` с `ObservableList<ColumnVM>` и `ObservableList<CardVM>`
- [ ] `BoardController` + `board.fxml`: горизонтальный `HBox` колонок,
      каждая колонка — `VBox` с заголовком и `ListView<CardVM>`
- [ ] CSS: цвета меток, индикаторы приоритета, дедлайна

Этап 4. **Доска: CRUD колонок и карточек**
- [ ] Создать/переименовать/удалить колонку
- [ ] Создать карточку в колонке
- [ ] Открыть карточку → `CardDetailController` (модальное окно):
      title, description, priority, dueDate, assignee, labels, комментарии
- [ ] Обновление отправляет `version`, при 409 — перезагрузить карточку
      и показать сообщение «карточка изменена другим пользователем»
- [ ] Удалить карточку

Этап 5. **Drag-and-Drop**
- [ ] `ListCell<CardVM>` с `setOnDragDetected`, передаёт UUID карточки
- [ ] Колонка-цель: `setOnDragOver`, `setOnDragDropped` — вычисляет
      `targetPosition` (позиция между соседями: среднее между двумя
      соседними `position`, или `max+1024`, если в конец)
- [ ] Вызов `CardApi.move(id, targetColumnId, targetPosition)`
- [ ] Оптимистичный UI: сначала двигаем локально, при ошибке — откат

Этап 6. **Real-time (STOMP)**
- [ ] `BoardSocket` подключается к `/ws`, CONNECT с Authorization
- [ ] Подписка на `/topic/boards/{id}` при открытии доски,
      отписка при закрытии
- [ ] `BoardEventHandler` диспатчит по `type` в `BoardViewModel`
      (все мутации — через `Platform.runLater`)
- [ ] Игнорировать события, которые инициировал текущий пользователь
      (`event.userId == session.user.id` и локально уже применено) —
      либо всегда применять, если модель идемпотентна (по id карточки)

Этап 7. **Участники + активность**
- [ ] Панель участников доски в правой колонке или в отдельном меню
- [ ] Добавление участника по email, удаление, изменение роли (PATCH — TODO:
      в API не видно `PATCH /members/{userId}` — значит убираем изменение роли)
- [ ] Экран ленты активности доски (`ActivityApi.getActivity`)

Этап 8. **Админ-панель**
- [ ] `AdminController` + `admin.fxml`
- [ ] Форма создания пользователя: username, email, displayName,
      password, role
- [ ] Таблица пользователей (если на сервере добавим `GET /api/admin/users`)
- [ ] Удаление пользователя (если добавим)

Этап 9. **Полировка**
- [ ] Глобальная обработка ошибок (`Dialogs.error`)
- [ ] Индикатор загрузки / статус соединения STOMP
- [ ] README с инструкцией: bootstrap админа, запуск клиента

---

## 7. Технические заметки

- **JSON**: Jackson `ObjectMapper` c `registerModule(new JavaTimeModule())`
  и `disable(WRITE_DATES_AS_TIMESTAMPS)` — чтобы `Instant` читался как
  ISO-8601, как отдаёт сервер.
- **Потоки**: все сетевые вызовы — в `CompletableFuture` /
  `HttpClient.sendAsync`. UI-код только в JavaFX Application Thread
  (`Platform.runLater`).
- **`record` из `java.lang.Record`** для DTO — просто и удобно, Jackson
  умеет (с `jackson-module-parameter-names` или компиляцией с
  `-parameters`).
  → В `build.gradle` добавить: `compileJava { options.compilerArgs += '-parameters' }`.
- **Позиции колонок/карточек**: `double`. Новая позиция в середине —
  `(prev + next) / 2`. В начало — `first - 1024`. В конец — `last + 1024`.
  В пустую колонку — `1024`.
- **Обработка 401**: `ApiClient` пытается `refresh` один раз; если и он
  401 — выбрасывает `AuthExpiredException`, UI перехватывает и
  возвращает на экран логина.
- **STOMP без SockJS**: используем spring-websocket `WebSocketStompClient`
  с `StandardWebSocketClient`. CONNECT-заголовки:
  `Authorization: Bearer <token>` — читаются `StompAuthChannelInterceptor`
  на сервере.

---

## 8. Текущий статус

Формат: `- [x]` — сделано, `- [ ]` — в работе/не начато.
Обновлять после каждой завершённой подзадачи.

- [x] План согласован и записан (этот файл)
- [x] Git repo инициализирован, remote `origin` указывает на
      `https://github.com/niknarav/diplom.git` (пуш делает пользователь)
- [x] **Изменения на сервере** (вариант 2):
      - Добавлен `POST/GET/DELETE /api/admin/users`
        (`AdminUserController` + `AdminUserService` + `CreateUserRequest`),
        защищён `@PreAuthorize("hasRole('ADMIN')")`.
      - Удалён `POST /api/auth/register`; из `AuthService` убран `register`;
        DTO `RegisterRequest` удалён.
      - `SecurityConfig`: `@EnableMethodSecurity`, `permitAll` только на
        `/api/auth/login|refresh|logout`, swagger и ws-пути.
      - JWT переносит роль; `JwtAuthenticationFilter` и
        `StompAuthChannelInterceptor` выставляют `ROLE_ADMIN`/`ROLE_USER`;
        `UserPrincipal` расширен `UserRole role`.
      - `WebSocketConfig`: `/ws` — plain STOMP (для JavaFX клиента),
        `/ws-sockjs` — существующий SockJS.
      - `AdminBootstrapRunner` + `AdminBootstrapProperties` — при старте
        создаёт admin, если его нет. Настраивается через
        `app.bootstrap.admin.*` / env: `ADMIN_USERNAME`, `ADMIN_EMAIL`,
        `ADMIN_PASSWORD`, `ADMIN_DISPLAY_NAME`, `ADMIN_BOOTSTRAP_ENABLED`.
        Дефолт: `admin / admin123 / admin@kanban.local` — **сменить в prod**.
      - Тесты: `BaseIntegrationTest` теперь логинится под admin и создаёт
        пользователей через `/api/admin/users`; новый
        `AdminUserControllerTest` (create/list/403/401/409);
        `AuthControllerTest` почищен (register-тесты удалены, добавлен
        `me_returnsCurrentUser`).
      - Компиляция main+test: OK. Service-тесты: OK.
        Integration-тесты требуют Docker (Testcontainers); на машине
        разработчика Docker не установлен — запуск отложен до среды,
        где он есть.
- [x] Этап 0: скаффолд клиента
      - `build.gradle` (JavaFX 21 через `org.openjfx.javafxplugin`, Jackson,
        spring-messaging/spring-websocket, Tyrus standalone-client,
        SLF4J + Logback), `settings.gradle`, `gradle.properties`.
      - Gradle wrapper 9.4.1 (скопирован из сервера), `gradlew` исполняемый.
      - `.gitignore`, `README.md`.
      - `ClientApplication` — точка входа JavaFX, пустое окно с заголовком
        «Канбан» и подписью с адресом сервера.
      - `AppConfig` — читает/создаёт `~/.kanban-client/config.properties`
        (ключ `server.baseUrl`, дефолт `http://localhost:8080`).
      - `util/I18n` + `resources/ru/diplom/client/i18n/messages_ru.properties`
        — русские строки (вход, списки, доска, карточка, админ).
      - `resources/ru/diplom/client/css/app.css` — базовая тема.
      - `resources/logback.xml` — консольный аппендер, UTF-8.
      - Проверено: `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 1: аутентификация клиента
      - `model/UserRole` + `model/auth/{LoginRequest,RefreshRequest,AuthResponse,UserResponse}`
        — record-зеркала серверных DTO.
      - `api/ApiClient` — `HttpClient`-обёртка, Jackson (JavaTimeModule,
        ParameterNamesModule, `FAIL_ON_UNKNOWN_PROPERTIES=false`),
        авто-рефреш при 401 (один повтор, через supplier/BooleanSupplier).
      - `api/ApiException`, `api/AuthExpiredException`, `api/ProblemDetail`
        (минимальное зеркало Spring ProblemDetail).
      - `api/AuthApi` — login/refresh/logout/me.
      - `session/Session` — токены + профиль, потокобезопасный.
      - `session/Services` — корневой DI-контейнер: `AppConfig`, `Session`,
        `ApiClient`, `AuthApi`; связка refresh-колбэка.
      - `view/SceneRouter` — переключение сцен, controllerFactory с
        инъекцией `(SceneRouter, Services)` в конструктор.
      - `view/LoginController` + `resources/ru/diplom/client/view/login.fxml`
        — форма логина: логин/пароль, read-only адрес сервера, подсказка с
        путём к `config.properties`, ссылка «нет аккаунта → к администратору»,
        ошибки на русском.
      - `view/BoardsPlaceholderController` + `boards-placeholder.fxml` —
        временная заглушка после логина: приветствие с именем, кнопка
        «Админ-панель» (только для ADMIN), кнопка «Выйти» (вызывает logout).
      - `util/{Dialogs,FxAsync}` — Alert-обёртки, `Task`-хелпер.
      - `ClientApplication` — стартует с `router.showLogin()`.
      - `app.css` расширен стилями логина.
      - Проверено: `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 2: список досок
      - `model/BoardRole`, `model/board/{BoardMemberResponse,BoardResponse,
        CreateBoardRequest,UpdateBoardRequest}` (record-зеркала).
      - `api/BoardApi` — `getBoards/create/update/delete` (Jackson
        `TypeReference<List<BoardResponse>>` для списка).
      - `Services` расширен `boardApi()`.
      - `view/BoardFormDialog` — единый диалог «создать/переименовать»
        (название + описание, кнопка OK заблокирована при пустом name).
      - `view/BoardsListController` + `resources/ru/diplom/client/view/boards-list.fxml`
        — верхняя панель (заголовок/Админ-панель/Выйти), панель действий
        (Создать/Переименовать/Удалить/Открыть/Обновить), `ListView`
        с кастомной ячейкой (название + описание + число участников).
        Двойной клик = «Открыть» (пока `Dialogs.info` «Этап 3»).
        Подтверждение удаления через `Alert.CONFIRMATION`.
        Корректно обрабатывается `AuthExpiredException` — возврат на логин.
      - `SceneRouter.showBoards()` теперь грузит `boards-list.fxml`;
        `BoardsPlaceholderController` + `boards-placeholder.fxml` удалены.
      - `i18n/messages_ru.properties` — ключи `boards.*` (добавлены
        `name/description/open/refresh/deleteConfirm.*/noSelection/*Error`).
      - `app.css` — стили `.boards-root`, `.boards-list .list-cell`,
        `.board-cell-title`.
      - Проверено: `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 3: доска (view)
      - Полный набор DTO для доски: `model/Priority`, `model/ActivityAction`,
        `model/label/{LabelResponse,CreateLabelRequest}`,
        `model/comment/{CommentResponse,CreateCommentRequest,UpdateCommentRequest}`,
        `model/card/{CardResponse,CardDetailResponse,CreateCardRequest,
        UpdateCardRequest,MoveCardRequest}`,
        `model/column/{ColumnResponse,CreateColumnRequest,UpdateColumnRequest,
        MoveColumnRequest}`,
        `model/board/{BoardDetailResponse,AddMemberRequest}`,
        `model/activity/ActivityResponse`.
      - `api/BoardApi.getDetail(UUID)` + `api/LabelApi.getLabels(UUID)`;
        `Services.labelApi()`.
      - `view/BoardController` + `resources/ru/diplom/client/view/board.fxml`
        — верхняя панель («Назад к доскам», название доски, число участников,
        статус загрузки, «История» (пока заглушка), «Обновить»).
        Контент: `ScrollPane` > `HBox` колонок; каждая колонка — `VBox`
        с заголовком/счётчиком/WIP-индикатором и `ListView<CardResponse>`.
        Карточка: title, chips меток (цвет из сервера), бэйдж приоритета
        (LOW/MEDIUM/HIGH/CRITICAL — разные цвета), дедлайн, исполнитель,
        счётчик комментариев. Колонки и карточки сортируются по `position`.
      - `SceneRouter.showBoard(UUID)` — загружает `board.fxml`, после
        `load()` устанавливает `boardId` и запускает `loadBoard()`;
        `loadAndSet` теперь принимает `Consumer<Object> afterLoad`.
      - В `BoardsListController.onOpen` заглушка заменена на
        `router.showBoard(sel.id())`.
      - `i18n/messages_ru.properties` — добавлены ключи `board.loading/
        loadError/empty/wip/cards.empty/priority.*/noDueDate/noAssignee`.
      - `app.css` — стили `.board-root/.board-scroll/.column/.column-title/
        .column-count/.cards-list/.card/.card-title/.due-date/.assignee/
        .label-chip/.priority-badge/.priority-LOW|MEDIUM|HIGH|CRITICAL`.
      - Проверено: `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 4: CRUD колонок/карточек
      - `api/{ColumnApi,CardApi,CommentApi}` + `ApiClient.delete(path, type)`.
      - `view/ColumnFormDialog`, `view/CardCreateDialog`.
      - `BoardController`: кнопка «Добавить колонку», MenuButton «⋮»
        на каждой колонке (переименовать/удалить), «Добавить карточку»
        внизу колонки, двойной клик по карточке → модалка деталей.
      - `view/CardDetailController` (модальный `Stage` без FXML):
        title/description/priority/dueDate/assignee(read-only),
        метки (добавить/убрать), комментарии (добавить/изменить/удалить
        свои). Сохранение шлёт `version`; при 409 — предупреждение
        «карточка изменена другим пользователем» и перезагрузка.
      - i18n ключи `column.*`, `card.*`; CSS для меню/dashed-кнопок/
        comment-row/danger-button/label-chip-remove.
      - `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 5: drag-and-drop карточек
      - Переход с `ListView<CardResponse>` на `VBox` card-нод
        внутри `ScrollPane` в `BoardController.buildColumn`.
      - `DataFormat CARD_ID_FORMAT = application/x-kanban-card-id`
        (через `lookupMimeType`).
      - На card-нодах: `setOnDragDetected` (UUID в Dragboard),
        `setOnDragOver/Dropped` — дроп в верхнюю/нижнюю половину
        = вставить до/после карточки.
      - На `cardsBox` — drop для пустой области / конца колонки.
      - `computePositionAround`: left+right → среднее,
        only-left → last+1024, only-right → first-1024, пусто → 1024;
        перетаскиваемая карточка пропускается при поиске соседей.
      - CSS: `.card-dragging`, `.card.drop-before/after`,
        `.cards-box.drop-target`.
      - `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 6: real-time STOMP
      - `model/ws/BoardEvent` (без поля payload — MVP только триггерит
        перезагрузку).
      - `ws/BoardSocket`: `WebSocketStompClient` +
        `StandardWebSocketClient`, `MappingJackson2MessageConverter`
        с `ObjectMapper` от `ApiClient`, `ThreadPoolTaskScheduler`.
        CONNECT `Authorization: Bearer <access>`, subscribe
        `/topic/boards/{boardId}`, корректный `disconnect()`.
      - `BoardController.connectSocket/disconnectSocket`: подключаемся
        при `setBoardId`, дебаунс 250 мс перед `loadBoard()`,
        отключаемся при back / auth expiry. Ошибки — в statusLabel.
      - `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 7: участники + активность
      - `BoardApi.addMember/removeMember/getActivity` — POST/DELETE
        `/api/boards/{id}/members[/{userId}]`, GET `/activity`.
      - `MembersController` (модальный Stage): email + ChoiceBox(EDITOR|VIEWER)
        + список участников с «Убрать»; OWNER удалять нельзя. Reload
        через `boardApi.getDetail` после любой мутации.
      - `ActivityController` (модальный Stage): ListView событий
        (локализованные `activity.action.*`), «Обновить».
      - В шапке доски — кнопка **«Участники»** (`membersButton`),
        кнопка «История» открывает новую модалку вместо заглушки.
      - `i18n`: блоки `members.*`, `activity.*`, `board.membersBtn`.
      - Сборка: `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 8: админ-панель
      - DTO `model/admin/CreateUserRequest` (зеркало серверного DTO).
      - `api/AdminApi.createUser/listUsers/deleteUser` — эндпоинты
        `/api/admin/users`.
      - `Services.adminApi()`.
      - `AdminController` + `admin.fxml`: форма создания
        (username/email/displayName/password/role ChoiceBox),
        TableView пользователей (username/email/displayName/role/createdAt
        — дата формата `dd.MM.yyyy HH:mm`, роль локализована),
        кнопка удаления (`danger-button`) с защитой от self-delete.
        Локальная валидация + ошибки с сервера из `ProblemDetail.detail`.
      - `SceneRouter.showAdmin()`;
        `BoardsListController.onAdmin` теперь вызывает роутер.
      - `i18n`: блок `admin.*` расширен ключами
        `deleteUser/usersList/empty/back/createdAt/loadError/createError/
        deleteError/cannotDeleteSelf/deleteConfirm.*/validation.*`.
      - Сборка: `./gradlew build -x test` — BUILD SUCCESSFUL.
- [x] Этап 9: полировка, README
      - `ClientApplication`: `Thread.setDefaultUncaughtExceptionHandler`
        показывает `Dialogs.error` для необработанных ошибок
        (с учётом `AuthExpiredException` и `ProblemDetail.detail`).
      - `BoardSocket.State (CONNECTING/CONNECTED/DISCONNECTED)` +
        `Consumer<State> onState` параметр у `connect(...)`.
      - `BoardController.updateWsState` + `wsStatusLabel` в `board.fxml`
        + стили `.ws-status.ws-connected|connecting|disconnected` в CSS
        + ключи `board.ws.connecting|connected|disconnected` в i18n.
      - `README.md` переработан: требования к JDK,
        команды запуска/сборки, детали `config.properties`,
        env-переменные bootstrap-админа, обзор возможностей
        и ограничения MVP.
      - Сборка: `./gradlew build -x test` — BUILD SUCCESSFUL.

**Следующий шаг при возобновлении**: Все 10 этапов (0–9) закрыты.
При возобновлении работа переходит в режим «доработки по запросу»
— функциональная проверка с живым PostgreSQL, дополнительные
фичи сверх MVP (persisted refresh, изменение роли участника через
новый серверный PATCH, локализация кроме ru, и т.п.).

---

## 9. Команды для быстрой проверки

```bash
# запустить сервер (из diplom/server)
./gradlew bootRun

# запустить клиент (из diplom/client, после Этапа 0)
./gradlew run

# путь к конфигу клиента
~/.kanban-client/config.properties
```

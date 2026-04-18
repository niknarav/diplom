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
- [ ] Этап 0: скаффолд
- [ ] Этап 1: аутентификация
- [ ] Этап 2: список досок
- [ ] Этап 3: доска (view)
- [ ] Этап 4: CRUD колонок/карточек
- [ ] Этап 5: drag-and-drop
- [ ] Этап 6: real-time STOMP
- [ ] Этап 7: участники + активность
- [ ] Этап 8: админ-панель
- [ ] Этап 9: полировка, README
- [ ] Изменения на сервере: защита /register, bootstrap админа,
      добавить endpoint `/ws` без SockJS

**Следующий шаг при возобновлении**: начать Этап 0 — создать
`build.gradle`, `settings.gradle`, Gradle wrapper (скопировать из
`diplom/server/gradle/wrapper/`), `ClientApplication`, `AppConfig`,
пустое окно с заголовком «Kanban».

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

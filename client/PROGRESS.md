# Kanban client — журнал прогресса

Живой журнал фактически выполненной работы по клиенту. Обновляется
после каждой завершённой подзадачи. Если сессия прервана — новая
сессия читает `PLAN.md` (что делаем и почему) и этот файл (что уже
сделано фактически), после чего продолжает с ближайшей невыполненной
подзадачи.

Соглашения:
- Даты в формате `YYYY-MM-DD`.
- Пути — от корня репозитория (`diplom/...`).
- Каждая запись: что сделано, какие файлы затронуты, что проверено.

---

## 2026-04-19

### Этап 0 — скаффолд клиента — ✅

- **Gradle-каркас**
  - `diplom/client/settings.gradle` — `rootProject.name = 'client'`,
    foojay-resolver для toolchain.
  - `diplom/client/build.gradle` — Java 21, plugin
    `org.openjfx.javafxplugin` 0.1.0 (`javafx.controls`, `javafx.fxml`,
    v21.0.4), application plugin (`mainClass =
    ru.diplom.client.ClientApplication`). Зависимости: Jackson
    (`databind`, `jsr310`, `parameter-names`) 2.18.2, Spring
    `spring-messaging`/`spring-websocket` 6.2.1, jakarta websocket API
    2.2.0, Tyrus `tyrus-standalone-client` 2.1.5, SLF4J 2.0.16 +
    Logback 1.5.12. `compileJava { options.compilerArgs += '-parameters';
    encoding = UTF-8 }`.
  - `diplom/client/gradle.properties` — `-Xmx1g`, UTF-8, parallel.
  - `diplom/client/gradle/wrapper/` — `gradle-wrapper.jar` и
    `gradle-wrapper.properties` скопированы из `diplom/server` (Gradle
    9.4.1).
  - `diplom/client/gradlew`, `gradlew.bat` — скопированы, `gradlew`
    исполняемый.
  - `diplom/client/.gitignore` — `.gradle/`, `build/`, IDE-файлы.
  - `diplom/client/README.md` — инструкция запуска, конфиг, bootstrap
    админа.

- **Исходники (скаффолд)**
  - `src/main/java/ru/diplom/client/ClientApplication.java` — точка
    входа JavaFX: пустое окно «Канбан», подпись с адресом сервера из
    `AppConfig`.
  - `src/main/java/ru/diplom/client/config/AppConfig.java` — record
    `AppConfig(serverBaseUrl)`. Читает/создаёт
    `~/.kanban-client/config.properties` с дефолтом
    `server.baseUrl=http://localhost:8080`. UI менять адрес не должен
    — только правка файла.
  - `src/main/java/ru/diplom/client/util/I18n.java` — обёртка над
    `ResourceBundle`, локаль `ru_RU` через `Locale.of`, методы `t(key)`
    и `t(key, args...)` (MessageFormat).

- **Ресурсы**
  - `src/main/resources/ru/diplom/client/i18n/messages_ru.properties`
    — русские строки: common.*, login.*, boards.*, board.*, card.*,
    admin.*.
  - `src/main/resources/ru/diplom/client/css/app.css` — базовая тема
    (`.root`, `.app-title`).
  - `src/main/resources/logback.xml` — консольный аппендер, UTF-8,
    уровень `ru.diplom.client` = DEBUG.

- **Проверено**
  - `./gradlew compileJava` — OK (29 сек, зависимости скачались).
  - `./gradlew build -x test` — BUILD SUCCESSFUL.
  - Окружение: `/usr/libexec/java_home -v 21` указывает на
    `/Library/Java/JavaVirtualMachines/liberica-jdk-21-full.jdk`.
    В системном `JAVA_HOME` указан несуществующий `jdk-26+35`, поэтому
    при запуске надо `export JAVA_HOME=…liberica-jdk-21…` или прописать
    `org.gradle.java.home` в `gradle.properties`.

**Что дальше**: Этап 1 — аутентификация (DTO, ApiClient, AuthApi,
Session, LoginController+login.fxml, SceneRouter).

### Этап 1 — аутентификация — ✅

- **DTO (`model/`)**
  - `model/UserRole.java` — enum {USER, ADMIN}.
  - `model/auth/LoginRequest.java` — record(username, password).
  - `model/auth/RefreshRequest.java` — record(refreshToken).
  - `model/auth/UserResponse.java` — record(id UUID, username, email,
    displayName, avatarUrl, role UserRole, createdAt Instant).
  - `model/auth/AuthResponse.java` — record(accessToken, refreshToken,
    user UserResponse).

- **API-слой (`api/`)**
  - `api/ProblemDetail.java` — record(type, title, status, detail,
    instance, errors Map). `@JsonIgnoreProperties(ignoreUnknown = true)`.
  - `api/ApiException.java` — `RuntimeException`, хранит `statusCode` и
    `ProblemDetail`; хелперы `isUnauthorized/isForbidden/isConflict/isNotFound`.
  - `api/AuthExpiredException.java` — сигнал UI вернуться на логин.
  - `api/ApiClient.java` — `HttpClient` + Jackson `ObjectMapper`
    (`JavaTimeModule`, `ParameterNamesModule`, `WRITE_DATES_AS_TIMESTAMPS=off`,
    `FAIL_ON_UNKNOWN_PROPERTIES=off`). Методы: `get/post/patch/delete`
    (`withAuth=true`) и `postNoAuth`/`postNoAuthVoid` (для login/refresh/logout).
    Авто-рефреш на 401 — один повтор через `refresher.getAsBoolean()`.
    Повтор собирает новый `HttpRequest` из оригинала, копируя все заголовки
    кроме `Authorization`, затем заново ставит токен.
  - `api/AuthApi.java` — `login/refresh/logout/me`; login/refresh/logout
    идут через `postNoAuth*`.

- **Сессия и корень зависимостей (`session/`)**
  - `session/Session.java` — потокобезопасное состояние (accessToken,
    refreshToken, UserResponse). Методы `set(AuthResponse)`,
    `updateTokens`, `setUser`, `clear`, `isAuthenticated`, `isAdmin`.
  - `session/Services.java` — корневой контейнер: AppConfig, Session,
    ApiClient, AuthApi. В конструкторе подключает `accessTokenSupplier`
    и `refresher` к `ApiClient`. `tryRefresh()` при неуспехе очищает сессию.

- **UI (`view/`, `util/`)**
  - `util/Dialogs.java` — `error/info/warning` через `Alert`, безопасные
    для вызова с любого потока.
  - `util/FxAsync.java` — `run(Callable, onSuccess, onError)` — запускает
    задачу в демон-треде, колбэки — в JavaFX-треде.
  - `view/SceneRouter.java` — `Stage` + `Services`, `showLogin()`,
    `showBoards()` (пока заглушка). `controllerFactory` находит конструктор
    `(SceneRouter, Services)`; если его нет — пробует default-конструктор
    и при `RouterAware` вызывает `init`.
  - `view/LoginController.java` — поля (username, password, server,
    error, hint). `onSubmit` валидирует на пустоту, запускает
    `FxAsync.run`, по успеху кладёт токены в `Session` и переходит на
    boards. Ошибки: 400/401 → «Неверный логин или пароль», сеть → «Нет
    связи с сервером», прочие ApiException → `problem.detail`.
  - `resources/ru/diplom/client/view/login.fxml` — карточка по центру
    (`StackPane` + `VBox`), GridPane с полями, Hyperlink-подсказка, кнопка
    `primary-button`, всё по русским ключам (`%login.*`).
  - `view/BoardsPlaceholderController.java` +
    `resources/ru/diplom/client/view/boards-placeholder.fxml` — временная
    после-логин сцена: приветствие с displayName/username, кнопка «Выйти»
    (logout через refresh-токен и очистка сессии), кнопка «Админ-панель»
    (видна только ADMIN, пока `Dialogs.info`).
  - `ClientApplication.java` — `init()` создаёт `Services`, `start()`
    задаёт min-размер окна и вызывает `router.showLogin()`.
  - `app.css` расширен: `.login-root/.login-card/.login-title/.server-value/
    .hint/.error-label/.primary-button` + hover/disabled состояния.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL (~10 сек).
  - Реальный логин не проверялся: требует работающий сервер + Postgres
    (а Docker на машине отсутствует). После первого запуска Postgres
    достаточно `cd diplom/server && ./gradlew bootRun` и
    `cd diplom/client && ./gradlew run`; дефолтные креды:
    `admin / admin123`.

**Что дальше**: Этап 2 — список досок
(`BoardApi` + `BoardsListController` + `boards-list.fxml` вместо
`boards-placeholder.fxml`).

### Этап 2 — список досок — ✅

- **DTO (`model/`)**
  - `model/BoardRole` — enum {OWNER, EDITOR, VIEWER}.
  - `model/board/BoardMemberResponse` — record(id UUID, user UserResponse,
    role BoardRole, joinedAt Instant).
  - `model/board/BoardResponse` — record(id, name, description, owner
    UserResponse, createdAt, updatedAt, members List<BoardMemberResponse>).
  - `model/board/CreateBoardRequest` — record(name, description).
  - `model/board/UpdateBoardRequest` — record(name, description).

- **API**
  - `api/BoardApi.java` — `getBoards()` (через Jackson
    `TypeReference<List<BoardResponse>>`), `create(name, description)`,
    `update(UUID id, name, description)`, `delete(UUID id)`.
  - `session/Services` — добавлено поле `boardApi`, геттер `boardApi()`.

- **UI**
  - `view/BoardFormDialog.java` — статический диалог с названием
    (`TextField`) и описанием (`TextArea`), кнопка OK блокируется при
    пустом имени. Возвращает `Optional<BoardFormDialog.Result(name,
    description)>`. Методы `showCreate()` и `showEdit(name, description)`.
  - `view/BoardsListController.java` — верхняя панель (заголовок с
    именем пользователя, кнопки «Админ-панель» для ADMIN и «Выйти»),
    панель действий (Создать/Переименовать/Удалить/Открыть/Обновить),
    `ListView<BoardResponse>` с кастомной ячейкой (название +
    «описание · Участников: N»). Двойной клик = «Открыть» → пока
    `Dialogs.info` (экран доски — Этап 3). Удаление — через
    `Alert.CONFIRMATION`. `AuthExpiredException` ловится и возвращает
    на логин с предупреждением.
  - `resources/ru/diplom/client/view/boards-list.fxml` — `VBox` с
    верхней панелью, панелью действий и `StackPane(ListView, пустая-метка)`.
  - `SceneRouter.showBoards()` — теперь грузит `boards-list.fxml`.
  - Удалены: `BoardsPlaceholderController.java` и `boards-placeholder.fxml`.
  - `i18n/messages_ru.properties` — в блоке `boards.*` добавлены
    `name`, `description`, `open`, `refresh`, `deleteConfirm.header`,
    `deleteConfirm.content`, `noSelection`, `loadError`, `saveError`,
    `deleteError`.
  - `app.css` — стили `.boards-root`, `.boards-list .list-cell`
    (hover/selected), `.board-cell-title`.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL (~9 сек).
  - Реальный прогон с сервером снова не выполнялся (Docker недоступен —
    Postgres не поднять локально в CI-подобном режиме; при запущенном
    Postgres это сведётся к `bootRun` + `./gradlew run`).

**Что дальше**: Этап 3 — экран доски. См. раздел «Следующий шаг при
возобновлении» в PLAN.md.

### Этап 3 — экран доски (view) — ✅

- **DTO-зеркала**
  - `model/Priority` (LOW/MEDIUM/HIGH/CRITICAL), `model/ActivityAction`
    (9 значений, ровно как на сервере).
  - `model/label/LabelResponse(id,name,color)`, `CreateLabelRequest(name,color)`.
  - `model/comment/CommentResponse(id,author,text,createdAt,editedAt)`,
    `CreateCommentRequest(text)`, `UpdateCommentRequest(text)`.
  - `model/card/CardResponse(id,title,description,position,priority,
    dueDate LocalDate,assignee,createdBy,createdAt,updatedAt,version,
    labels,commentCount)`.
  - `model/card/CardDetailResponse(…,comments)`.
  - `model/card/CreateCardRequest/UpdateCardRequest/MoveCardRequest`.
  - `model/column/ColumnResponse(id,name,position,wipLimit,createdAt,cards)`.
  - `model/column/CreateColumnRequest/UpdateColumnRequest/MoveColumnRequest`.
  - `model/board/BoardDetailResponse(…,columns)`, `AddMemberRequest(email,role)`.
  - `model/activity/ActivityResponse(id,user,action,targetType,targetId,details,createdAt)`.

- **API**
  - `api/BoardApi.getDetail(UUID)` → `BoardDetailResponse`.
  - `api/LabelApi.getLabels(UUID)` → `List<LabelResponse>`.
  - `session/Services` — добавлен `labelApi()`.

- **UI**
  - `view/BoardController.java`
    - Поля `backButton/titleLabel/membersLabel/refreshButton/
      activityButton/statusLabel/columnsBox/emptyLabel`.
    - `setBoardId(UUID)` + `loadBoard()` — асинхронная загрузка через
      `FxAsync.run`.
    - Рендер: сортировка колонок и карточек по `position`; каждая
      колонка — `VBox`(header, wipLabel, `ListView<CardResponse>`);
      `setPlaceholder` для пустых колонок.
    - Карточка (`CardCell`): заголовок `.card-title`, FlowPane чипов
      меток (inline-style `-fx-background-color` из `color` сервера),
      meta-HBox с приоритет-бэйджем, дедлайном (формат `dd.MM.yyyy`),
      исполнителем, числом комментариев.
    - `onBack` → `router.showBoards()`, `onRefresh` → повторная
      загрузка, `onActivity` → `Dialogs.info` (Этап 7).
    - `AuthExpiredException` → очистка сессии и возврат на логин.
  - `resources/ru/diplom/client/view/board.fxml` — верхняя панель
    (Назад / title / Members-label / spacer / статус / «История» /
    «Обновить»), `Separator`, `StackPane` с `ScrollPane` (pannable,
    `fitToHeight=true`, hbar=AS_NEEDED, vbar=NEVER) содержащим
    `HBox` колонок, и пустой меткой поверх.
  - `SceneRouter.loadAndSet` теперь принимает `Consumer<Object> afterLoad`;
    `showBoard(UUID)` передаёт коллбэк, который в `BoardController`
    вызывает `setBoardId` и `loadBoard`.
  - `BoardsListController.onOpen` — заменён `Dialogs.info` на
    `router.showBoard(sel.id())`; двойной клик уже раньше вызывал
    `onOpen`.

- **Ресурсы**
  - `i18n/messages_ru.properties` — в блоке `board.*` добавлены:
    `loading`, `loadError`, `empty`, `wip`, `cards.empty`,
    `priority.LOW|MEDIUM|HIGH|CRITICAL`, `noDueDate`, `noAssignee`.
  - `app.css` — большой блок стилей `.board-root`, `.board-scroll`,
    `.column`, `.column-title`, `.column-count`, `.cards-list*`,
    `.card`, `.card-title`, `.due-date`, `.assignee`, `.label-chip`,
    `.priority-badge` + 4 класса по приоритетам.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL (~9 сек).
  - Функциональная проверка с сервером — отложена (см. примечания
    Этапа 1/2 про Docker/Postgres).

**Что дальше**: Этап 4 — CRUD колонок и карточек. См. PLAN.md
«Следующий шаг при возобновлении».

### Этап 4 — CRUD колонок и карточек — ✅

- **API-слой**
  - `api/ColumnApi.java` — `create(boardId,name,wipLimit)`,
    `update(boardId,columnId,name,wipLimit)`, `move(boardId,columnId,position)`,
    `delete(boardId,columnId)`. Endpoint-формы совпадают с сервером
    (`/api/boards/{boardId}/columns[/…]`).
  - `api/CardApi.java` — `create(columnId,title,description,priority,
    dueDate,assigneeId)`, `getDetail(id)`, `update(id,UpdateCardRequest)`,
    `move(id,targetColumnId,position)`, `delete(id)`,
    `addLabel(id,labelId)`, `removeLabel(id,labelId)`.
  - `api/CommentApi.java` — `add(cardId,text)`, `update(cardId,id,text)`,
    `delete(cardId,id)`.
  - `api/ApiClient` — добавлен перегруженный `delete(path, responseType)`:
    `DELETE /api/cards/{id}/labels/{labelId}` возвращает `CardResponse`.
  - `session/Services` — добавлены `columnApi()/cardApi()/commentApi()`.

- **UI: колонки**
  - `view/ColumnFormDialog.java` — диалог «Создать/Переименовать колонку»
    (имя + опциональный WIP-лимит, валидация числа).
  - `view/CardCreateDialog.java` — упрощённое создание карточки
    (только заголовок; остальные поля — в модалке деталей).
  - `view/BoardController`:
    - Кнопка **«Добавить колонку»** в верхней панели → `onAddColumn`.
    - Каждая колонка: в заголовке `MenuButton`
      «⋮» с пунктами «Переименовать» / «Удалить».
    - Внизу каждой колонки — кнопка **«Добавить карточку»**.
    - Двойной клик по карточке → открытие модалки деталей.
    - Все операции перезагружают доску после успеха (`loadBoard()`).
    - `setBusy` блокирует и `addColumnButton`.
  - `board.fxml` — добавлена кнопка `#onAddColumn`.

- **UI: модалка деталей карточки**
  - `view/CardDetailController.java` — открывается через
    `open(router, services, boardId, cardId, onClose)`; модальный `Stage`
    без FXML (динамический контент).
    - Поля: title, description, priority (ChoiceBox с локализацией
      через `StringConverter`, включая null = «—»), dueDate (DatePicker),
      assignee (read-only label — полноценный picker делаем на Этапе 7
      вместе с участниками).
    - Метки: текущие отображаются чипами с кнопкой «×» (удаление);
      `MenuButton` «Добавить метку» содержит `availableLabels - attached`.
    - Комментарии: список сортируется по `createdAt`; для собственных
      комментариев доступны «Изменить» (TextInputDialog) и «Удалить».
      Добавление через поле снизу.
    - Сохранение: `UpdateCardRequest(title,description,priority,
      dueDate,assigneeId,version)`. При 409 — показываем предупреждение
      «Карточка изменена другим пользователем» и перезагружаем карточку
      (получаем новый `version` и актуальные поля).
    - Удаление: подтверждение через `Alert`, затем `cardApi.delete`,
      закрытие окна.
    - `onHidden` колбэк: при `changed=true` родительский
      `BoardController.loadBoard()` обновляет доску.
    - Ошибки: унифицированная обработка с ключами i18n
      (`card.loadError/saveError/deleteError/labelError/
      comment.saveError/comment.deleteError`).

- **Ресурсы**
  - `i18n/messages_ru.properties` — добавлены блоки `column.*`
    (create/rename/menu/wipLimit/deleteConfirm/errors) и `card.*`
    (create/delete/labels/comment/errors/priority.none/title.required).
  - `css/app.css` — добавлены стили `.column-menu` (плоская «⋮»-кнопка),
    `.column-add-card` (dashed-рамка), `.card-detail-root`,
    `.section-title`, `.comment-row`, `.label-chip-remove`,
    `.danger-button`.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL (UI-тестов на клиенте
    в MVP нет; функциональная проверка с сервером отложена — Docker/
    Postgres не поднят на машине).

**Что дальше**: Этап 5 — drag-and-drop карточек между колонками.
Подробности — в PLAN.md, раздел «Этап 5».

### Этап 5 — drag-and-drop карточек — ✅

- **Архитектурное решение**
  - Переход с `ListView<CardResponse>` на «родной» `VBox` из card-нод
    внутри `ScrollPane`. Причина: DnD-обработчики JavaFX проще
    навешивать на обычные узлы, чем на внутренности ячеек `ListView`.

- **Механика DnD**
  - Создан `DataFormat CARD_ID_FORMAT` =
    `application/x-kanban-card-id` (через `lookupMimeType`, чтобы
    не конфликтовать с уже зарегистрированным форматом).
  - В `buildCardNode` (в `BoardController`): у каждой card-ноды
    повешены `setOnDragDetected` (кладёт UUID в Dragboard,
    `TransferMode.MOVE`, добавляет класс `.card-dragging`) и
    `setOnDragDone` (снимает класс).
  - У card-ноды также есть `setOnDragOver/Exited/Dropped` —
    дроп поверх карточки означает «вставить ДО» (верхняя половина
    ноды, `.drop-before`) или «ПОСЛЕ» (нижняя половина, `.drop-after`)
    этой карточки.
  - У `cardsBox` (VBox-обёртки колонки) — `installColumnDropTarget`:
    дроп на пустую область / между карточками → добавить в конец.
    Класс `.drop-target` подсвечивает VBox.
  - Вычисление `targetPosition` — в `computePositionAround`:
    - если слева и справа нет соседей (колонка пуста) — `1024.0`;
    - в начало — `first.position - 1024`;
    - в конец — `last.position + 1024`;
    - между `left` и `right` — `(left.position + right.position) / 2`;
    - при поиске соседей пропускается сама перетаскиваемая карточка
      (чтобы перемещение внутри одной колонки не считало её за
      соседа).
  - Guard: если drop на ту же карточку или она уже последняя
    в колонке — `moveCard` не вызывается.

- **Сетевой вызов**
  - `moveCard(cardId, targetColumnId, position)` →
    `services.cardApi().move(...)` в фоне через `FxAsync.run`;
    по успеху — `loadBoard()`. По ошибке — показываем и всё равно
    `loadBoard()`, чтобы UI синхронизировался с реальным состоянием
    (МВП-откат без локальной оптимистики).

- **UI/CSS**
  - `board.fxml` — изменений не потребовалось.
  - `css/app.css` — добавлены `.cards-box`, `.cards-scroll`,
    `.cards-box.drop-target` (голубой пунктир), `.card-dragging`
    (opacity 0.5), `.card.drop-before` (синяя полоса сверху),
    `.card.drop-after` (синяя полоса снизу).
  - `ScrollPane` внутри колонки — вертикальный скролл карточек
    в длинных колонках (был пробел: в Этапе 3 вертикальный скролл
    в FXML был отключён).

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL.
  - Функциональная проверка с сервером отложена (Docker/Postgres).

### Этап 6 — real-time STOMP — ✅

- **DTO**
  - `model/ws/BoardEvent.java` — record(type, boardId, userId, timestamp);
    `@JsonIgnoreProperties(ignoreUnknown=true)` — поле `payload` в MVP
    не используется (любое событие = перезагрузка доски).

- **STOMP-клиент**
  - `ws/BoardSocket.java`:
    - `StandardWebSocketClient` (plain ws/wss) + `WebSocketStompClient`
      (spring-websocket). Сервер — plain STOMP-endpoint `/ws` (не SockJS).
    - `MappingJackson2MessageConverter` с `ObjectMapper` от `ApiClient`
      (с `JavaTimeModule` и `ParameterNamesModule`).
    - `ThreadPoolTaskScheduler` (daemon, 1 поток) для heartbeat-а.
    - CONNECT header `Authorization: Bearer <access>` — читается
      серверным `StompAuthChannelInterceptor`.
    - Subscribe на `/topic/boards/{boardId}` с `StompFrameHandler`:
      `getPayloadType → BoardEvent.class`, `handleFrame → listener`.
    - `disconnect()` — корректно закрывает сессию, останавливает
      клиент и ThreadPoolTaskScheduler. Устойчив к ошибкам в каждой
      стадии.
    - `toWsUrl(baseUrl)` — `http://` → `ws://`, `https://` → `wss://`.

- **Интеграция**
  - `BoardController`:
    - Поле `BoardSocket boardSocket`, `connectSocket()` вызывается из
      `setBoardId(...)` после закрытия предыдущего соединения.
    - Колбэк события — дебаунс 250 мс (`scheduleDebouncedReload`)
      чтобы batch-операции не триггерили серию `loadBoard()`.
    - `onBack()`, `handleError(AuthExpiredException)` и
      `showSaveError(AuthExpiredException)` — `disconnectSocket()`
      перед переходом.
    - Ошибки сокета не всплывают модально — показываем
      ключ `board.ws.error` в `statusLabel` (серый текст в шапке).
  - `i18n`: `board.ws.error=Real-time обновления отключены: нет связи
    с сервером`.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL.

### Этап 7 — участники + активность — ✅

- **API**
  - `api/BoardApi.addMember(boardId,email,BoardRole)` — POST
    `/api/boards/{boardId}/members`, тело `AddMemberRequest(email, role)`.
  - `api/BoardApi.removeMember(boardId,userId)` — DELETE
    `/api/boards/{boardId}/members/{userId}`.
  - `api/BoardApi.getActivity(boardId, limit)` — GET
    `/api/boards/{boardId}/activity?limit={limit}`,
    `TypeReference<List<ActivityResponse>>`.

- **UI: участники доски**
  - `view/MembersController.java` — модальный `Stage` (без FXML):
    форма добавления (email + `ChoiceBox<BoardRole>` EDITOR/VIEWER +
    «Добавить»), `ListView<BoardMemberResponse>` (отображаемое имя +
    роль + email), кнопка «Убрать» (блокируется для OWNER),
    подтверждение через `Alert.CONFIRMATION`, reload через
    `boardApi.getDetail(boardId)`. Колбэк `onClose(changed)` —
    родительский `BoardController.loadBoard()` при изменениях.
  - `BoardController`: кнопка **«Участники»** → `onMembers`; поле
    `currentBoard` кеширует `BoardDetailResponse`, чтобы в модалку
    сразу передавать актуальный список участников.

- **UI: лента активности**
  - `view/ActivityController.java` — модальный `Stage`:
    `ListView<ActivityResponse>` (строка «имя + действие + timestamp»,
    ниже `details`). Действия локализованы через `activity.action.*`
    (все 9 значений enum). Кнопка «Обновить» перечитывает ленту
    (`boardApi.getActivity(boardId, 100)`).
  - `BoardController`: кнопка **«История»** открывает
    `ActivityController.open(router, services, boardId)`.

- **Ресурсы**
  - `board.fxml` — добавлена кнопка `membersButton` (`%board.membersBtn`).
  - `i18n/messages_ru.properties` — блоки `members.*`, `activity.*`,
    ключ `board.membersBtn`, плюс `board.ws.error`.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL.

### Этап 8 — админ-панель — ✅

- **DTO**
  - `model/admin/CreateUserRequest.java` — record(username, email,
    password, displayName, role UserRole). Зеркалит серверный
    `server/.../dto/admin/CreateUserRequest.java`.

- **API**
  - `api/AdminApi.java`:
    - `createUser(username,email,password,displayName,role)` →
      POST `/api/admin/users` → `UserResponse`.
    - `listUsers()` → GET `/api/admin/users` →
      `List<UserResponse>` (через `TypeReference`).
    - `deleteUser(UUID id)` → DELETE `/api/admin/users/{id}`.
  - `session/Services` — добавлен `adminApi()`.

- **UI**
  - `view/AdminController.java` + `resources/ru/diplom/client/view/admin.fxml`:
    - Верх: кнопка «Назад к доскам», заголовок `%admin.title`,
      статус, «Обновить».
    - Форма «Создать пользователя» (GridPane 4 колонки × 3 строки):
      username / email / displayName / password / role
      (`ChoiceBox<UserRole>` с локализацией через `StringConverter`,
      по умолчанию USER). Кнопка «Создать пользователя»
      (`primary-button`) + `error-label`. Локальная валидация
      (username 3–30, email содержит `@`, displayName ≤50,
      password 6–100, role не null) с ключами `admin.validation.*`;
      серверные ошибки — из `ProblemDetail.detail` (через
      `admin.createError`).
    - `TableView<UserResponse>` с колонками username / email /
      displayName / role / createdAt (дата `dd.MM.yyyy HH:mm`, роль —
      локализованная строка через кастомный `TableCell`).
    - Кнопка «Удалить пользователя» (`danger-button`) в заголовке
      таблицы: блокируется, если ничего не выбрано или выбран сам
      текущий пользователь; дополнительная проверка `cannotDeleteSelf`
      перед подтверждением. Удаление — `Alert.CONFIRMATION` →
      `adminApi.deleteUser` → локальный `items.remove(sel)`.
    - `AuthExpiredException` → возврат на логин.
    - `emptyLabel` показывается, если таблица пуста.
  - `SceneRouter.showAdmin()` — загружает `admin.fxml`.
  - `BoardsListController.onAdmin` — заменён `Dialogs.info` заглушка
    на `router.showAdmin()`. Кнопка «Админ-панель» по-прежнему
    видна только при `session.isAdmin()`.

- **Ресурсы**
  - `i18n/messages_ru.properties`, блок `admin.*`: добавлены
    `deleteUser/usersList/empty/back/createdAt/loadError/createError/
    deleteError/cannotDeleteSelf/deleteConfirm.header|content/
    validation.username|email|displayName|password|role`.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL.

**Что дальше**: Этап 9 — полировка (глобальная обработка ошибок,
индикатор состояния STOMP в шапке доски, README с инструкциями по
bootstrap админа и запуску клиента).

### Этап 9 — полировка + README — ✅

- **Глобальная обработка ошибок**
  - `ClientApplication.init` — `Thread.setDefaultUncaughtExceptionHandler`
    (`ClientApplication::onUncaught`). Падение вне `FxAsync.run` больше
    не происходит молча.
  - Логика: `AuthExpiredException` игнорируется (контроллеры сами
    его ловят и уводят на логин); остальное — `Dialogs.error` с
    `ProblemDetail.detail`, либо `err.getMessage()`,
    либо именем класса исключения. Лог — `log.error(...)`.

- **Индикатор состояния STOMP**
  - `BoardSocket.State` enum `CONNECTING/CONNECTED/DISCONNECTED` +
    новый параметр `Consumer<State> onState` у `connect(...)`.
    CONNECTING — сразу до `connectAsync`; CONNECTED — в `afterConnected`;
    DISCONNECTED — из `handleTransportError`/`handleException`
    и при отсутствии access-токена.
  - `BoardController.updateWsState` — переключает стили/текст
    `wsStatusLabel` (● с локализованными `board.ws.connecting|connected|
    disconnected`). Вызов — через `Platform.runLater`.
  - `board.fxml` — новая `Label fx:id="wsStatusLabel"` между
    `statusLabel` и `addColumnButton`, styleClass `ws-status`.
  - `css/app.css` — стили `.ws-status.ws-connected|connecting|disconnected`
    (зелёный/янтарный/красный пилюльный бейдж).
  - `i18n`: `board.ws.connecting=подключение…`, `board.ws.connected=онлайн`,
    `board.ws.disconnected=оффлайн`.

- **README**
  - `README.md` расширен: требования (JDK 21, совет по `JAVA_HOME`),
    команды запуска (`bootRun` + `./gradlew run`) и сборки
    (`./gradlew build -x test`), подробности `config.properties`
    (ws/wss автоматически), таблица env-переменных bootstrap-админа
    (`ADMIN_BOOTSTRAP_ENABLED/USERNAME/PASSWORD/EMAIL/DISPLAY_NAME`),
    обзор возможностей клиента, список ограничений MVP
    (ru-only, plain WebSocket без SockJS, без PATCH роли участника,
    refresh-токены не персистятся). Отсылки на `PLAN.md`/`PROGRESS.md`.

- **Проверено**
  - `./gradlew build -x test` — BUILD SUCCESSFUL.

**Итог**: MVP-клиент готов; все 10 этапов плана (0–9) закрыты.
Фактическая функциональная проверка с сервером требует живой
PostgreSQL и не выполнялась в автоматическом режиме (Docker
на машине разработчика отсутствует) — код собирается, статически
корректен, FXML-имена полей совпадают с контроллерами.

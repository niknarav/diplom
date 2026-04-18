# Задача: создать все JPA-модели для Kanban Board

## Общие правила для ВСЕХ моделей

- Пакет: `ru.diplom.server.models`
- Enum-ы: `ru.diplom.server.models.enums`
- Аннотации Lombok: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@EqualsAndHashCode(onlyExplicitlyIncluded = true)`
- НЕ использовать `@Data` — он ломает JPA из-за `equals`/`hashCode` по всем полям
- `@EqualsAndHashCode.Include` ставить ТОЛЬКО на поле `id`
- Все `id` типа `UUID` с `@GeneratedValue(strategy = GenerationType.UUID)`, кроме Role (там Long)
- Все даты — `Instant` в UTC
- `@Table(name = "...")` — имена таблиц в snake_case, множественном числе (users, boards, cards)
- НЕ использовать зарезервированные слова SQL в именах таблиц (users вместо user, board_columns вместо columns)
- Все enum-поля — `@Enumerated(EnumType.STRING)`
- Связи `@ManyToOne` — по умолчанию `fetch = FetchType.LAZY`
- Связи `@OneToMany` — `cascade = CascadeType.ALL, orphanRemoval = true`
- `createdAt` — автозаполнение через `@PrePersist`, аннотация `@Column(nullable = false, updatable = false)`
- `updatedAt` — автозаполнение через `@PrePersist` и `@PreUpdate`
- Строковые поля — указывать `length` в `@Column` согласно ограничениям ниже

---

## Enum: UserRole

Пакет: `ru.diplom.server.models.enums`

Значения:
- USER
- ADMIN

---

## Enum: BoardRole

Пакет: `ru.diplom.server.models.enums`

Значения:
- OWNER
- EDITOR
- VIEWER

---

## Enum: Priority

Пакет: `ru.diplom.server.models.enums`

Значения:
- LOW
- MEDIUM
- HIGH
- CRITICAL

---

## Enum: ActivityAction

Пакет: `ru.diplom.server.models.enums`

Значения:
- CARD_CREATED
- CARD_MOVED
- CARD_UPDATED
- CARD_DELETED
- COLUMN_CREATED
- COLUMN_DELETED
- MEMBER_ADDED
- MEMBER_REMOVED
- BOARD_UPDATED

---

## Модель: UserEntity

Таблица: `users`

Поля:
- `id` — UUID, PK
- `username` — String, unique, not null, length 30
- `email` — String, unique, not null
- `password` — String, not null
- `displayName` — String, not null, length 50, column name `display_name`
- `avatarUrl` — String, nullable, column name `avatar_url`
- `role` — UserRole enum, not null, default USER
- `createdAt` — Instant, not null, auto-fill через @PrePersist

В `@PrePersist`: если `role == null`, установить `UserRole.USER`.

---

## Модель: RefreshTokenEntity

Таблица: `refresh_tokens`

Поля:
- `id` — UUID, PK
- `token` — String, unique, not null
- `user` — ManyToOne → UserEntity, not null, LAZY
- `expiresAt` — Instant, not null, column name `expires_at`
- `revoked` — boolean, not null, default false
- `createdAt` — Instant, not null, auto-fill

---

## Модель: BoardEntity

Таблица: `boards`

Поля:
- `id` — UUID, PK
- `name` — String, not null, length 100
- `description` — String, nullable, length 500
- `owner` — ManyToOne → UserEntity, not null, LAZY
- `createdAt` — Instant, not null, auto-fill
- `updatedAt` — Instant, not null, auto-fill через @PrePersist и @PreUpdate
- `members` — OneToMany → BoardMemberEntity, mappedBy = "board", cascade ALL, orphanRemoval true
- `columns` — OneToMany → BoardColumnEntity, mappedBy = "board", cascade ALL, orphanRemoval true

---

## Модель: BoardMemberEntity

Таблица: `board_members`

Поля:
- `id` — UUID, PK
- `board` — ManyToOne → BoardEntity, not null, LAZY
- `user` — ManyToOne → UserEntity, not null, LAZY
- `role` — BoardRole enum, not null
- `joinedAt` — Instant, not null, auto-fill через @PrePersist, column name `joined_at`

Уникальный constraint: `@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"board_id", "user_id"}))`

---

## Модель: BoardColumnEntity

Таблица: `board_columns`

Поля:
- `id` — UUID, PK
- `board` — ManyToOne → BoardEntity, not null, LAZY
- `name` — String, not null, length 50
- `position` — double, not null (fractional indexing для drag-n-drop)
- `wipLimit` — Integer, nullable, column name `wip_limit`
- `createdAt` — Instant, not null, auto-fill
- `cards` — OneToMany → CardEntity, mappedBy = "column", cascade ALL, orphanRemoval true, `@OrderBy("position ASC")`

---

## Модель: CardEntity

Таблица: `cards`

Поля:
- `id` — UUID, PK
- `column` — ManyToOne → BoardColumnEntity, not null, LAZY, column name `column_id`
- `title` — String, not null, length 200
- `description` — String, nullable, length 5000
- `position` — double, not null (fractional indexing)
- `priority` — Priority enum, not null, default MEDIUM
- `dueDate` — LocalDate, nullable, column name `due_date`
- `assignee` — ManyToOne → UserEntity, nullable, LAZY
- `createdBy` — ManyToOne → UserEntity, not null, LAZY, column name `created_by`
- `createdAt` — Instant, not null, auto-fill
- `updatedAt` — Instant, not null, auto-fill
- `version` — Long, аннотация `@Version` (оптимистическая блокировка)
- `labels` — ManyToMany → LabelEntity, `@JoinTable(name = "card_labels", joinColumns = @JoinColumn(name = "card_id"), inverseJoinColumns = @JoinColumn(name = "label_id"))`
- `comments` — OneToMany → CommentEntity, mappedBy = "card", cascade ALL, orphanRemoval true, `@OrderBy("createdAt ASC")`

В `@PrePersist`: если `priority == null`, установить `Priority.MEDIUM`.

---

## Модель: LabelEntity

Таблица: `labels`

Поля:
- `id` — UUID, PK
- `board` — ManyToOne → BoardEntity, not null, LAZY
- `name` — String, not null, length 30
- `color` — String, not null, length 7 (формат hex: #FF5733)

Уникальный constraint: `@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"board_id", "name"}))`

---

## Модель: CommentEntity

Таблица: `comments`

Поля:
- `id` — UUID, PK
- `card` — ManyToOne → CardEntity, not null, LAZY
- `author` — ManyToOne → UserEntity, not null, LAZY
- `text` — String, not null, length 2000
- `createdAt` — Instant, not null, auto-fill
- `editedAt` — Instant, nullable, column name `edited_at`

---

## Модель: ActivityEntity

Таблица: `activities`

Поля:
- `id` — UUID, PK
- `board` — ManyToOne → BoardEntity, not null, LAZY
- `user` — ManyToOne → UserEntity, not null, LAZY
- `action` — ActivityAction enum, not null
- `targetType` — String, not null, length 20, column name `target_type`
- `targetId` — UUID, not null, column name `target_id`
- `details` — String, nullable, length 1000 (JSON-строка с доп. информацией)
- `createdAt` — Instant, not null, auto-fill

---

## Важно

- Каждая модель — отдельный файл
- Каждый enum — отдельный файл
- Не забыть импорты Jakarta Persistence и Lombok
- `@JoinColumn(name = "...")` указывать явно на всех ManyToOne
- Имена колонок в БД — snake_case: `display_name`, `avatar_url`, `created_at`, `updated_at`, `due_date`, `wip_limit`, `expires_at`, `joined_at`, `edited_at`, `target_type`, `target_id`, `created_by`
- Если имя Java-поля совпадает с именем колонки в snake_case (Hibernate по умолчанию конвертирует camelCase → snake_case), `@Column(name = "...")` можно не указывать. Но на полях где есть другие атрибуты (@Column nullable, unique, length) — указать name явно для читаемости
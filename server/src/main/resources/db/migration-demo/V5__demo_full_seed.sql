-- Demo seed: board with all roles, 2 sprints, 20 cards
-- Password for all demo users: demo123

DO $$
DECLARE
    -- users
    u_ivan    uuid := '11111111-0000-0000-0000-000000000001';
    u_anna    uuid := '11111111-0000-0000-0000-000000000002';
    u_petr    uuid := '11111111-0000-0000-0000-000000000003';
    u_elena   uuid := '11111111-0000-0000-0000-000000000004';
    u_sergey  uuid := '11111111-0000-0000-0000-000000000005';
    u_olga    uuid := '11111111-0000-0000-0000-000000000006';
    u_aleksey uuid := '11111111-0000-0000-0000-000000000007';

    -- board
    b_id      uuid := '22222222-0000-0000-0000-000000000001';

    -- columns
    c_todo    uuid := '33333333-0000-0000-0000-000000000001';
    c_refine  uuid := '33333333-0000-0000-0000-000000000002';
    c_wip     uuid := '33333333-0000-0000-0000-000000000003';
    c_rtest   uuid := '33333333-0000-0000-0000-000000000004';
    c_testing uuid := '33333333-0000-0000-0000-000000000005';
    c_merge   uuid := '33333333-0000-0000-0000-000000000006';
    c_done    uuid := '33333333-0000-0000-0000-000000000007';

    -- sprints
    s1        uuid := '44444444-0000-0000-0000-000000000001';
    s2        uuid := '44444444-0000-0000-0000-000000000002';

    -- labels
    l_back    uuid := '55555555-0000-0000-0000-000000000001';
    l_front   uuid := '55555555-0000-0000-0000-000000000002';
    l_bug     uuid := '55555555-0000-0000-0000-000000000003';
    l_api     uuid := '55555555-0000-0000-0000-000000000004';
    l_tests   uuid := '55555555-0000-0000-0000-000000000005';

    -- Sprint 1 cards (all in "Готово")
    c1_1  uuid := '66666666-0000-0000-0000-000000000001';
    c1_2  uuid := '66666666-0000-0000-0000-000000000002';
    c1_3  uuid := '66666666-0000-0000-0000-000000000003';
    c1_4  uuid := '66666666-0000-0000-0000-000000000004';
    c1_5  uuid := '66666666-0000-0000-0000-000000000005';
    c1_6  uuid := '66666666-0000-0000-0000-000000000006';

    -- Sprint 2 cards (spread across all columns, 2 per column)
    c2_td1 uuid := '77777777-0000-0000-0000-000000000001';
    c2_td2 uuid := '77777777-0000-0000-0000-000000000002';
    c2_rf1 uuid := '77777777-0000-0000-0000-000000000003';
    c2_rf2 uuid := '77777777-0000-0000-0000-000000000004';
    c2_wp1 uuid := '77777777-0000-0000-0000-000000000005';
    c2_wp2 uuid := '77777777-0000-0000-0000-000000000006';
    c2_rt1 uuid := '77777777-0000-0000-0000-000000000007';
    c2_rt2 uuid := '77777777-0000-0000-0000-000000000008';
    c2_ts1 uuid := '77777777-0000-0000-0000-000000000009';
    c2_ts2 uuid := '77777777-0000-0000-0000-000000000010';
    c2_mg1 uuid := '77777777-0000-0000-0000-000000000011';
    c2_mg2 uuid := '77777777-0000-0000-0000-000000000012';
    c2_dn1 uuid := '77777777-0000-0000-0000-000000000013';
    c2_dn2 uuid := '77777777-0000-0000-0000-000000000014';

    -- BCrypt hash of "demo123" ($2y$ is accepted by Spring Security)
    pwd     text := '$2y$10$xPIo6GZPgWvY1qOcJfPJ7uSgX6TdBH7vUBit9QjqFlCcsu0q/4Md2';

BEGIN

-- ─────────────────────────────────────────────
-- USERS
-- ─────────────────────────────────────────────
INSERT INTO users (id, username, email, password, display_name, role) VALUES
    (u_ivan,    'ivan_owner',    'ivan@demo.local',    pwd, 'Иван Козлов',       'USER'),
    (u_anna,    'anna_editor',   'anna@demo.local',    pwd, 'Анна Смирнова',     'USER'),
    (u_petr,    'petr_dev',      'petr@demo.local',    pwd, 'Пётр Иванов',       'USER'),
    (u_elena,   'elena_dev',     'elena@demo.local',   pwd, 'Елена Кузнецова',   'USER'),
    (u_sergey,  'sergey_tester', 'sergey@demo.local',  pwd, 'Сергей Попов',      'USER'),
    (u_olga,    'olga_tester',   'olga@demo.local',    pwd, 'Ольга Васильева',   'USER'),
    (u_aleksey, 'aleksey_viewer','aleksey@demo.local', pwd, 'Алексей Новиков',   'USER')
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- BOARD
-- ─────────────────────────────────────────────
INSERT INTO boards (id, name, description, owner_id) VALUES
    (b_id, 'Demo Kanban', 'Демонстрационная доска со спринтами и ролями', u_ivan)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- BOARD MEMBERS (все 5 ролей)
-- ─────────────────────────────────────────────
INSERT INTO board_members (id, board_id, user_id, role) VALUES
    (gen_random_uuid(), b_id, u_ivan,    'OWNER'),
    (gen_random_uuid(), b_id, u_anna,    'EDITOR'),
    (gen_random_uuid(), b_id, u_petr,    'DEVELOPER'),
    (gen_random_uuid(), b_id, u_elena,   'DEVELOPER'),
    (gen_random_uuid(), b_id, u_sergey,  'TESTER'),
    (gen_random_uuid(), b_id, u_olga,    'TESTER'),
    (gen_random_uuid(), b_id, u_aleksey, 'VIEWER')
ON CONFLICT (board_id, user_id) DO NOTHING;

-- ─────────────────────────────────────────────
-- COLUMNS
-- ─────────────────────────────────────────────
INSERT INTO board_columns (id, board_id, name, position, wip_limit) VALUES
    (c_todo,    b_id, 'К выполнению',           1.0, NULL),
    (c_refine,  b_id, 'В уточнении',             2.0, NULL),
    (c_wip,     b_id, 'В работе',                3.0, 3),
    (c_rtest,   b_id, 'Готов к тестированию',    4.0, NULL),
    (c_testing, b_id, 'На тестировании',          5.0, 3),
    (c_merge,   b_id, 'На слиянии',              6.0, NULL),
    (c_done,    b_id, 'Готово',                   7.0, NULL)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- LABELS
-- ─────────────────────────────────────────────
INSERT INTO labels (id, board_id, name, color) VALUES
    (l_back,  b_id, 'Backend',   '#3b82f6'),
    (l_front, b_id, 'Frontend',  '#8b5cf6'),
    (l_bug,   b_id, 'Bug',       '#ef4444'),
    (l_api,   b_id, 'API',       '#f59e0b'),
    (l_tests, b_id, 'Тесты',     '#10b981')
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- SPRINTS
-- ─────────────────────────────────────────────
INSERT INTO sprints (id, board_id, name, goal, start_date, end_date, status) VALUES
    (s1, b_id, 'Спринт 1',
     'Реализовать базовую аутентификацию и управление досками',
     CURRENT_DATE - INTERVAL '28 days',
     CURRENT_DATE - INTERVAL '14 days',
     'COMPLETED'),
    (s2, b_id, 'Спринт 2',
     'Реализовать Scrum-доску с ролями и тестированием',
     CURRENT_DATE - INTERVAL '7 days',
     CURRENT_DATE + INTERVAL '7 days',
     'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- SPRINT 1 CARDS (все в колонке "Готово")
-- ─────────────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c1_1, c_done, 'Регистрация и вход пользователя',
     'Реализовать JWT-аутентификацию, refresh-токены и хранение пароля через BCrypt.',
     1.0, 'HIGH', CURRENT_DATE - INTERVAL '15 days',
     u_petr, u_sergey, u_ivan, 8, s1),

    (c1_2, c_done, 'Создание и удаление досок',
     'API для CRUD операций с досками, проверка прав владельца.',
     2.0, 'HIGH', CURRENT_DATE - INTERVAL '15 days',
     u_elena, u_olga, u_ivan, 5, s1),

    (c1_3, c_done, 'Управление колонками',
     'Добавление, переименование, удаление колонок. WIP-лимиты.',
     3.0, 'MEDIUM', CURRENT_DATE - INTERVAL '16 days',
     u_petr, u_sergey, u_ivan, 3, s1),

    (c1_4, c_done, 'Создание карточек задач',
     'CRUD для карточек, приоритет, срок выполнения, позиция.',
     4.0, 'MEDIUM', CURRENT_DATE - INTERVAL '16 days',
     u_elena, u_olga, u_ivan, 5, s1),

    (c1_5, c_done, 'Управление участниками доски',
     'Приглашение участников, назначение ролей EDITOR/VIEWER.',
     5.0, 'LOW', CURRENT_DATE - INTERVAL '17 days',
     u_petr, u_sergey, u_ivan, 3, s1),

    (c1_6, c_done, 'WebSocket уведомления об изменениях',
     'STOMP-подписка на события доски, дебаунс обновлений.',
     6.0, 'MEDIUM', CURRENT_DATE - INTERVAL '14 days',
     u_elena, u_olga, u_ivan, 5, s1)
ON CONFLICT (id) DO NOTHING;

-- Labels for sprint 1 cards
INSERT INTO card_labels (card_id, label_id) VALUES
    (c1_1, l_back),  (c1_1, l_api),
    (c1_2, l_back),
    (c1_3, l_back),  (c1_3, l_front),
    (c1_4, l_front),
    (c1_5, l_back),  (c1_5, l_api),
    (c1_6, l_back)
ON CONFLICT DO NOTHING;

-- ─────────────────────────────────────────────
-- SPRINT 2 CARDS (2 карточки в каждой колонке)
-- ─────────────────────────────────────────────

-- К выполнению (2 карточки без исполнителя)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_td1, c_todo, 'Добавить фильтрацию задач по исполнителю',
     'На странице доски добавить фильтр по assignee. Учесть пагинацию.',
     1.0, 'MEDIUM', CURRENT_DATE + INTERVAL '12 days',
     NULL, NULL, u_ivan, 3, s2),

    (c2_td2, c_todo, 'Уведомления об истекающем сроке',
     'Email и push-уведомление за 24 часа до due_date.',
     2.0, 'LOW', CURRENT_DATE + INTERVAL '14 days',
     NULL, NULL, u_ivan, 5, s2)
ON CONFLICT (id) DO NOTHING;

-- В уточнении (2 карточки — разработчики назначены, уточняем требования)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_rf1, c_refine, 'Экспорт задач в CSV',
     'Возможность выгрузить все задачи доски в CSV-файл.',
     1.0, 'LOW', CURRENT_DATE + INTERVAL '10 days',
     u_petr, NULL, u_anna, 3, s2),

    (c2_rf2, c_refine, 'История активности по карточке',
     'На странице карточки показывать лог всех изменений.',
     2.0, 'MEDIUM', CURRENT_DATE + INTERVAL '9 days',
     u_elena, NULL, u_anna, 5, s2)
ON CONFLICT (id) DO NOTHING;

-- В работе (2 карточки — срочные, URGENT: due ≤ 3 дня)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_wp1, c_wip, 'Роли DEVELOPER и TESTER для участников',
     'Добавить новые роли в enum BoardRole, фильтрацию при выборе исполнителя и тестировщика.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '1 day',
     u_petr, u_sergey, u_ivan, 5, s2),

    (c2_wp2, c_wip, 'Страница карточки (отдельный экран)',
     'Открывать карточку на отдельной странице, а не в попапе. Показывать спринт и тестировщика.',
     2.0, 'HIGH', CURRENT_DATE + INTERVAL '2 days',
     u_elena, u_olga, u_ivan, 8, s2)
ON CONFLICT (id) DO NOTHING;

-- Готов к тестированию (2 карточки — разработчик сдал, тестировщик назначен)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_rt1, c_rtest, 'Смена статуса карточки через комбо-бокс',
     'На странице карточки добавить выпадающий список для смены колонки. Доступно только тестировщику и владельцу.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '3 days',
     u_petr, u_sergey, u_ivan, 3, s2),

    (c2_rt2, c_rtest, 'Срочные карточки выделяются красным',
     'Задачи с due_date ≤ сегодня+3 отображать в верхней части колонки с красной рамкой.',
     2.0, 'MEDIUM', CURRENT_DATE + INTERVAL '5 days',
     u_elena, u_olga, u_ivan, 2, s2)
ON CONFLICT (id) DO NOTHING;

-- На тестировании (2 карточки — тестировщик проверяет, одна URGENT)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_ts1, c_testing, 'Kanban-доска для спринта',
     'Отдельный экран с колонками спринта. Без drag-and-drop.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '2 days',
     u_petr, u_sergey, u_ivan, 8, s2),

    (c2_ts2, c_testing, 'Бэклог с управлением спринтами',
     'Список задач вне спринтов, возможность добавить задачу в активный спринт.',
     2.0, 'MEDIUM', CURRENT_DATE + INTERVAL '6 days',
     u_elena, u_olga, u_ivan, 5, s2)
ON CONFLICT (id) DO NOTHING;

-- На слиянии (2 карточки — code review пройден)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_mg1, c_merge, 'Демо-данные для демонстрации',
     'SQL-миграция с тестовыми пользователями, досками, спринтами и задачами.',
     1.0, 'MEDIUM', CURRENT_DATE + INTERVAL '4 days',
     u_petr, u_sergey, u_ivan, 2, s2),

    (c2_mg2, c_merge, 'Интернационализация UI (i18n)',
     'Все строки в messages_ru.properties. Поддержка новых ключей для ролей и спринтов.',
     2.0, 'LOW', CURRENT_DATE + INTERVAL '7 days',
     u_elena, u_olga, u_ivan, 3, s2)
ON CONFLICT (id) DO NOTHING;

-- Готово (2 карточки спринта 2 — уже завершены)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (c2_dn1, c_done, 'Убрать drag-and-drop с доски',
     'Перетаскивание карточек между колонками убрано. Смена колонки только через страницу карточки.',
     7.0, 'MEDIUM', CURRENT_DATE - INTERVAL '2 days',
     u_petr, u_sergey, u_ivan, 2, s2),

    (c2_dn2, c_done, 'Фильтрация участников по роли',
     'При выборе исполнителя — только DEVELOPER, при выборе тестировщика — только TESTER.',
     8.0, 'MEDIUM', CURRENT_DATE - INTERVAL '1 day',
     u_elena, u_olga, u_ivan, 3, s2)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- LABELS FOR SPRINT 2 CARDS
-- ─────────────────────────────────────────────
INSERT INTO card_labels (card_id, label_id) VALUES
    (c2_td1, l_front),
    (c2_td2, l_back),  (c2_td2, l_api),
    (c2_rf1, l_back),  (c2_rf1, l_api),
    (c2_rf2, l_front), (c2_rf2, l_back),
    (c2_wp1, l_back),
    (c2_wp2, l_front),
    (c2_rt1, l_front), (c2_rt1, l_back),
    (c2_rt2, l_front),
    (c2_ts1, l_tests), (c2_ts1, l_front),
    (c2_ts2, l_tests), (c2_ts2, l_back),
    (c2_mg1, l_back),
    (c2_mg2, l_front),
    (c2_dn1, l_bug),   (c2_dn1, l_front),
    (c2_dn2, l_back),  (c2_dn2, l_front)
ON CONFLICT DO NOTHING;

-- ─────────────────────────────────────────────
-- COMMENTS (на нескольких карточках)
-- ─────────────────────────────────────────────
INSERT INTO comments (id, card_id, author_id, text, created_at) VALUES
    -- Sprint 1 done cards
    (gen_random_uuid(), c1_1, u_sergey, 'Тестирование пройдено. Авторизация работает корректно.', now() - INTERVAL '20 days'),
    (gen_random_uuid(), c1_1, u_petr,   'Добавил refresh-токен с TTL 7 дней, как обсуждали.', now() - INTERVAL '21 days'),

    (gen_random_uuid(), c1_2, u_olga,   'Проверила удаление доски — каскадное удаление работает.', now() - INTERVAL '18 days'),

    -- Sprint 2 urgent cards
    (gen_random_uuid(), c2_wp1, u_petr,    'Роли добавлены в enum, миграция V4 применена.', now() - INTERVAL '1 day'),
    (gen_random_uuid(), c2_wp1, u_sergey,  'Буду тестировать сегодня, успеем до дедлайна.', now() - INTERVAL '12 hours'),
    (gen_random_uuid(), c2_wp1, u_ivan,    'Приоритет высокий — нужно до конца дня.', now() - INTERVAL '6 hours'),

    (gen_random_uuid(), c2_wp2, u_elena,   'Роутинг настроен, SceneRouter обновлён.', now() - INTERVAL '1 day'),
    (gen_random_uuid(), c2_wp2, u_olga,    'Спринт и тестировщик отображаются. Ссылка на спринт работает.', now() - INTERVAL '4 hours'),

    -- Testing column
    (gen_random_uuid(), c2_ts1, u_sergey,  'Начал тестирование. Колонки отображаются корректно.', now() - INTERVAL '3 hours'),
    (gen_random_uuid(), c2_ts1, u_petr,    'Исправил баг с позицией карточек — пересортировка при загрузке.', now() - INTERVAL '5 hours'),

    -- Merge column
    (gen_random_uuid(), c2_mg1, u_anna,    'Code review пройден. Можно мержить.', now() - INTERVAL '2 hours'),
    (gen_random_uuid(), c2_mg1, u_petr,    'Конфликты разрешены, PR обновлён.', now() - INTERVAL '1 hour'),

    -- Done sprint 2
    (gen_random_uuid(), c2_dn1, u_sergey,  'DnD удалён, проверил все сценарии — статус меняется только через страницу карточки.', now() - INTERVAL '2 days'),
    (gen_random_uuid(), c2_dn2, u_olga,    'Фильтрация работает: разработчики не попадают в список тестировщиков.', now() - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;

END $$;

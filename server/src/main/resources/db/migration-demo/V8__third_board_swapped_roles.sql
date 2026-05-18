-- V8: Third demo board "Платформа качества"
-- Testers from other boards → DEVELOPER here
-- Developers from other boards → TESTER here

DO $$
DECLARE
    -- ── пользователи (те же) ────────────────────────────────────────
    u_ivan    uuid := '11111111-0000-0000-0000-000000000001';
    u_anna    uuid := '11111111-0000-0000-0000-000000000002';
    u_petr    uuid := '11111111-0000-0000-0000-000000000003';  -- был DEVELOPER → теперь TESTER
    u_elena   uuid := '11111111-0000-0000-0000-000000000004';  -- была DEVELOPER → теперь TESTER
    u_sergey  uuid := '11111111-0000-0000-0000-000000000005';  -- был TESTER    → теперь DEVELOPER
    u_olga    uuid := '11111111-0000-0000-0000-000000000006';  -- была TESTER   → теперь DEVELOPER

    -- ── третья доска ─────────────────────────────────────────────────
    b3        uuid := '22222222-0000-0000-0000-000000000003';

    -- ── колонки ──────────────────────────────────────────────────────
    b3_todo   uuid := '33333333-0000-0000-0000-000000000021';
    b3_refine uuid := '33333333-0000-0000-0000-000000000022';
    b3_wip    uuid := '33333333-0000-0000-0000-000000000023';
    b3_rtest  uuid := '33333333-0000-0000-0000-000000000024';
    b3_test   uuid := '33333333-0000-0000-0000-000000000025';
    b3_merge  uuid := '33333333-0000-0000-0000-000000000026';
    b3_done   uuid := '33333333-0000-0000-0000-000000000027';

    -- ── метки ────────────────────────────────────────────────────────
    b3_l_back  uuid := '55555555-0000-0000-0000-000000000021';
    b3_l_front uuid := '55555555-0000-0000-0000-000000000022';
    b3_l_qa    uuid := '55555555-0000-0000-0000-000000000023';
    b3_l_bug   uuid := '55555555-0000-0000-0000-000000000024';
    b3_l_api   uuid := '55555555-0000-0000-0000-000000000025';

    -- ── спринт ────────────────────────────────────────────────────────
    b3_s1     uuid := '44444444-0000-0000-0000-000000000021';  -- завершённый
    b3_s2     uuid := '44444444-0000-0000-0000-000000000022';  -- активный

    -- ── карточки ──────────────────────────────────────────────────────
    -- Спринт 1 (завершённый) — всё в "Готово"
    b3_d1 uuid := '99999999-0000-0000-0000-000000000001';
    b3_d2 uuid := '99999999-0000-0000-0000-000000000002';
    b3_d3 uuid := '99999999-0000-0000-0000-000000000003';

    -- Спринт 2 (активный)
    b3_todo1  uuid := '99999999-0000-0000-0000-000000000011';
    b3_todo2  uuid := '99999999-0000-0000-0000-000000000012';
    b3_ref1   uuid := '99999999-0000-0000-0000-000000000013';
    b3_ref2   uuid := '99999999-0000-0000-0000-000000000014';
    b3_wip1   uuid := '99999999-0000-0000-0000-000000000015';
    b3_wip2   uuid := '99999999-0000-0000-0000-000000000016';
    b3_rt1    uuid := '99999999-0000-0000-0000-000000000017';
    b3_rt2    uuid := '99999999-0000-0000-0000-000000000018';
    b3_ts1    uuid := '99999999-0000-0000-0000-000000000019';
    b3_ts2    uuid := '99999999-0000-0000-0000-000000000020';
    b3_mg1    uuid := '99999999-0000-0000-0000-000000000021';
    b3_dn1    uuid := '99999999-0000-0000-0000-000000000022';

BEGIN

-- ─────────────────────────────────────────────
-- BOARD
-- ─────────────────────────────────────────────
INSERT INTO boards (id, name, description, owner_id) VALUES
    (b3, 'Платформа качества',
     'Доска с инвертированными ролями: тестировщики выступают разработчиками, разработчики — тестировщиками',
     u_ivan)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- BOARD MEMBERS (роли поменяны местами)
-- ─────────────────────────────────────────────
INSERT INTO board_members (id, board_id, user_id, role) VALUES
    (gen_random_uuid(), b3, u_ivan,   'OWNER'),
    (gen_random_uuid(), b3, u_anna,   'EDITOR'),
    (gen_random_uuid(), b3, u_sergey, 'DEVELOPER'),  -- был TESTER на других досках
    (gen_random_uuid(), b3, u_olga,   'DEVELOPER'),  -- была TESTER на других досках
    (gen_random_uuid(), b3, u_petr,   'TESTER'),     -- был DEVELOPER на других досках
    (gen_random_uuid(), b3, u_elena,  'TESTER')      -- была DEVELOPER на других досках
ON CONFLICT (board_id, user_id) DO NOTHING;

-- ─────────────────────────────────────────────
-- COLUMNS
-- ─────────────────────────────────────────────
INSERT INTO board_columns (id, board_id, name, position, wip_limit) VALUES
    (b3_todo,   b3, 'К выполнению',           1.0, NULL),
    (b3_refine, b3, 'В уточнении',             2.0, NULL),
    (b3_wip,    b3, 'В работе',                3.0, 3),
    (b3_rtest,  b3, 'Готов к тестированию',    4.0, NULL),
    (b3_test,   b3, 'На тестировании',          5.0, 3),
    (b3_merge,  b3, 'На слиянии',              6.0, NULL),
    (b3_done,   b3, 'Готово',                   7.0, NULL)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- LABELS
-- ─────────────────────────────────────────────
INSERT INTO labels (id, board_id, name, color) VALUES
    (b3_l_back,  b3, 'Backend',   '#3b82f6'),
    (b3_l_front, b3, 'Frontend',  '#8b5cf6'),
    (b3_l_qa,    b3, 'QA',        '#10b981'),
    (b3_l_bug,   b3, 'Bug',       '#ef4444'),
    (b3_l_api,   b3, 'API',       '#f59e0b')
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- SPRINTS
-- ─────────────────────────────────────────────
INSERT INTO sprints (id, board_id, name, goal, start_date, end_date, status) VALUES
    (b3_s1, b3, 'Спринт 1',
     'Настройка окружения и базовые QA-процессы',
     CURRENT_DATE - INTERVAL '21 days',
     CURRENT_DATE - INTERVAL '7 days',
     'COMPLETED'),
    (b3_s2, b3, 'Спринт 2',
     'Автоматизация тестирования и улучшение покрытия',
     CURRENT_DATE - INTERVAL '6 days',
     CURRENT_DATE + INTERVAL '8 days',
     'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- СПРИНТ 1 КАРТОЧКИ (в "Готово", разработчики — Сергей/Ольга, тестировщики — Пётр/Елена)
-- ─────────────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_d1, b3_done, 'Настройка тестового окружения',
     'Развернуть CI-среду, настроить тестовую БД и конфиги.',
     1.0, 'HIGH', CURRENT_DATE - INTERVAL '8 days',
     u_sergey, u_petr, u_ivan, 5, b3_s1),

    (b3_d2, b3_done, 'Написать E2E-тесты для авторизации',
     'Покрыть регистрацию, вход, обновление токена.',
     2.0, 'HIGH', CURRENT_DATE - INTERVAL '9 days',
     u_olga, u_elena, u_ivan, 8, b3_s1),

    (b3_d3, b3_done, 'Документация по процессу тестирования',
     'Описать тест-кейсы и порядок приёмки задач.',
     3.0, 'MEDIUM', CURRENT_DATE - INTERVAL '8 days',
     u_sergey, u_petr, u_anna, 3, b3_s1)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- СПРИНТ 2 КАРТОЧКИ (активный)
-- ─────────────────────────────────────────────

-- К выполнению
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_todo1, b3_todo, 'Тестирование модуля уведомлений',
     'Покрыть все сценарии отправки email и push-уведомлений.',
     1.0, 'MEDIUM', CURRENT_DATE + INTERVAL '10 days',
     NULL, NULL, u_ivan, 3, b3_s2),

    (b3_todo2, b3_todo, 'Нагрузочное тестирование API',
     'Запустить k6 сценарии для эндпоинтов досок и карточек.',
     2.0, 'LOW', CURRENT_DATE + INTERVAL '12 days',
     NULL, NULL, u_anna, 5, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- В уточнении
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_ref1, b3_refine, 'Регрессионные тесты для спринтов',
     'Проверить завершение спринта и перенос задач в бэклог.',
     1.0, 'MEDIUM', CURRENT_DATE + INTERVAL '8 days',
     u_sergey, NULL, u_anna, 5, b3_s2),

    (b3_ref2, b3_refine, 'Тест-план для ролевой модели',
     'Описать сценарии проверки прав OWNER/EDITOR/DEVELOPER/TESTER/VIEWER.',
     2.0, 'HIGH', CURRENT_DATE + INTERVAL '7 days',
     u_olga, NULL, u_anna, 3, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- В работе (срочные, due ≤ 3 дня)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_wip1, b3_wip, 'Автотесты для управления участниками',
     'Написать тесты на добавление/удаление участников с разными ролями.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '1 day',
     u_sergey, u_petr, u_ivan, 5, b3_s2),

    (b3_wip2, b3_wip, 'Проверка WIP-лимитов колонок',
     'Убедиться, что превышение лимита блокирует добавление карточек.',
     2.0, 'HIGH', CURRENT_DATE + INTERVAL '2 days',
     u_olga, u_elena, u_ivan, 3, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- Готов к тестированию
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_rt1, b3_rtest, 'Тесты для drag-and-drop карточек',
     'Проверить перемещение карточек между колонками и сохранение позиции.',
     1.0, 'MEDIUM', CURRENT_DATE + INTERVAL '4 days',
     u_sergey, u_petr, u_ivan, 3, b3_s2),

    (b3_rt2, b3_rtest, 'Проверка срочных задач (urgent highlighting)',
     'Убедиться, что карточки с due ≤ 3 дня подсвечиваются красным во всех представлениях.',
     2.0, 'HIGH', CURRENT_DATE + INTERVAL '3 days',
     u_olga, u_elena, u_anna, 2, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- На тестировании (одна срочная)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_ts1, b3_test, 'Интеграционные тесты WebSocket',
     'Проверить STOMP-подписки и получение событий при обновлении карточек.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '2 days',
     u_sergey, u_petr, u_ivan, 8, b3_s2),

    (b3_ts2, b3_test, 'Тесты фильтрации «Мои задачи»',
     'Проверить, что пользователь видит только свои карточки по ролям.',
     2.0, 'MEDIUM', CURRENT_DATE + INTERVAL '5 days',
     u_olga, u_elena, u_anna, 5, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- На слиянии
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_mg1, b3_merge, 'Отчёт о покрытии тестами',
     'Сформировать отчёт по unit и интеграционным тестам серверной части.',
     1.0, 'LOW', CURRENT_DATE + INTERVAL '6 days',
     u_sergey, u_petr, u_ivan, 2, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- Готово (завершённые из активного спринта)
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b3_dn1, b3_done, 'Тесты для фильтра по доске в «Мои задачи»',
     'Убедиться, что выбор доски корректно фильтрует задачи исполнителя и тестировщика.',
     4.0, 'MEDIUM', CURRENT_DATE - INTERVAL '1 day',
     u_olga, u_elena, u_anna, 3, b3_s2)
ON CONFLICT (id) DO NOTHING;

-- ─────────────────────────────────────────────
-- МЕТКИ ДЛЯ КАРТОЧЕК
-- ─────────────────────────────────────────────
INSERT INTO card_labels (card_id, label_id) VALUES
    (b3_d1,   b3_l_qa),   (b3_d1,   b3_l_back),
    (b3_d2,   b3_l_qa),   (b3_d2,   b3_l_api),
    (b3_d3,   b3_l_qa),
    (b3_ref1, b3_l_qa),   (b3_ref1, b3_l_back),
    (b3_ref2, b3_l_qa),
    (b3_wip1, b3_l_qa),   (b3_wip1, b3_l_api),
    (b3_wip2, b3_l_bug),
    (b3_rt1,  b3_l_front),(b3_rt1,  b3_l_qa),
    (b3_rt2,  b3_l_front),(b3_rt2,  b3_l_bug),
    (b3_ts1,  b3_l_back), (b3_ts1,  b3_l_api),
    (b3_ts2,  b3_l_qa),   (b3_ts2,  b3_l_front),
    (b3_mg1,  b3_l_qa),   (b3_mg1,  b3_l_back),
    (b3_dn1,  b3_l_qa),   (b3_dn1,  b3_l_front)
ON CONFLICT DO NOTHING;

-- ─────────────────────────────────────────────
-- КОММЕНТАРИИ
-- ─────────────────────────────────────────────
INSERT INTO comments (id, card_id, author_id, text, created_at) VALUES
    (gen_random_uuid(), b3_d1,   u_petr,   'Тестирование пройдено, окружение стабильно.', now() - INTERVAL '7 days'),
    (gen_random_uuid(), b3_d2,   u_elena,  'E2E-тесты прошли без ошибок на всех сценариях.', now() - INTERVAL '8 days'),

    (gen_random_uuid(), b3_wip1, u_sergey, 'Написал тесты на добавление участника. Удаление в процессе.', now() - INTERVAL '1 day'),
    (gen_random_uuid(), b3_wip1, u_petr,   'Проверил тесты на добавление — всё корректно, жду тесты на удаление.', now() - INTERVAL '10 hours'),
    (gen_random_uuid(), b3_wip2, u_olga,   'WIP-лимит проверила для трёх колонок, поведение соответствует ожиданиям.', now() - INTERVAL '4 hours'),

    (gen_random_uuid(), b3_ts1,  u_petr,   'WebSocket события приходят корректно. Нашёл один edge-case с задержкой.', now() - INTERVAL '2 hours'),
    (gen_random_uuid(), b3_ts1,  u_sergey, 'Edge-case воспроизвёл, исправляю.', now() - INTERVAL '1 hour'),

    (gen_random_uuid(), b3_mg1,  u_ivan,   'Отличное покрытие — 82%. Можно мержить.', now() - INTERVAL '3 hours'),

    (gen_random_uuid(), b3_dn1,  u_elena,  'Фильтр работает корректно для всех ролей.', now() - INTERVAL '1 day'),
    (gen_random_uuid(), b3_dn1,  u_olga,   'Подтверждаю — проверила сценарий тестировщика в «Мои задачи».', now() - INTERVAL '20 hours')
ON CONFLICT (id) DO NOTHING;

END $$;

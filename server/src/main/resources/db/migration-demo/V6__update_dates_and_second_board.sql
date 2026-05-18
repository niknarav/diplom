-- V6: refresh demo board dates to current + add second demo board "Мобильное приложение"

DO $$
DECLARE
    -- ── существующая доска ──────────────────────────────────────────
    s1       uuid := '44444444-0000-0000-0000-000000000001';
    s2       uuid := '44444444-0000-0000-0000-000000000002';

    c1_1  uuid := '66666666-0000-0000-0000-000000000001';
    c1_2  uuid := '66666666-0000-0000-0000-000000000002';
    c1_3  uuid := '66666666-0000-0000-0000-000000000003';
    c1_4  uuid := '66666666-0000-0000-0000-000000000004';
    c1_5  uuid := '66666666-0000-0000-0000-000000000005';
    c1_6  uuid := '66666666-0000-0000-0000-000000000006';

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

    -- ── пользователи (те же) ────────────────────────────────────────
    u_ivan    uuid := '11111111-0000-0000-0000-000000000001';
    u_anna    uuid := '11111111-0000-0000-0000-000000000002';
    u_petr    uuid := '11111111-0000-0000-0000-000000000003';
    u_elena   uuid := '11111111-0000-0000-0000-000000000004';
    u_sergey  uuid := '11111111-0000-0000-0000-000000000005';
    u_olga    uuid := '11111111-0000-0000-0000-000000000006';
    u_aleksey uuid := '11111111-0000-0000-0000-000000000007';

    -- ── вторая доска ────────────────────────────────────────────────
    b2        uuid := '22222222-0000-0000-0000-000000000002';

    b2_todo   uuid := '33333333-0000-0000-0000-000000000011';
    b2_wip    uuid := '33333333-0000-0000-0000-000000000012';
    b2_review uuid := '33333333-0000-0000-0000-000000000013';
    b2_test   uuid := '33333333-0000-0000-0000-000000000014';
    b2_done   uuid := '33333333-0000-0000-0000-000000000015';

    b2_l_ios  uuid := '55555555-0000-0000-0000-000000000011';
    b2_l_and  uuid := '55555555-0000-0000-0000-000000000012';
    b2_l_ux   uuid := '55555555-0000-0000-0000-000000000013';
    b2_l_bug  uuid := '55555555-0000-0000-0000-000000000014';
    b2_l_perf uuid := '55555555-0000-0000-0000-000000000015';

    b2_s1     uuid := '44444444-0000-0000-0000-000000000011';
    b2_s2     uuid := '44444444-0000-0000-0000-000000000012';

    -- карточки второй доски
    b2_c1_1   uuid := '88888888-0000-0000-0000-000000000001';
    b2_c1_2   uuid := '88888888-0000-0000-0000-000000000002';
    b2_c1_3   uuid := '88888888-0000-0000-0000-000000000003';
    b2_c1_4   uuid := '88888888-0000-0000-0000-000000000004';

    b2_c2_td1 uuid := '88888888-0000-0000-0000-000000000005';
    b2_c2_td2 uuid := '88888888-0000-0000-0000-000000000006';
    b2_c2_wp1 uuid := '88888888-0000-0000-0000-000000000007';
    b2_c2_wp2 uuid := '88888888-0000-0000-0000-000000000008';
    b2_c2_rv1 uuid := '88888888-0000-0000-0000-000000000009';
    b2_c2_ts1 uuid := '88888888-0000-0000-0000-000000000010';
    b2_c2_ts2 uuid := '88888888-0000-0000-0000-000000000011';
    b2_c2_dn1 uuid := '88888888-0000-0000-0000-000000000012';

BEGIN

-- ════════════════════════════════════════════════════════════════
-- 1. ОБНОВИТЬ ДАТЫ СУЩЕСТВУЮЩЕЙ ДЕМО-ДОСКИ
-- ════════════════════════════════════════════════════════════════

UPDATE sprints SET
    start_date = CURRENT_DATE - INTERVAL '28 days',
    end_date   = CURRENT_DATE - INTERVAL '14 days'
WHERE id = s1;

UPDATE sprints SET
    start_date = CURRENT_DATE - INTERVAL '7 days',
    end_date   = CURRENT_DATE + INTERVAL '7 days'
WHERE id = s2;

-- Спринт 1 — все в прошлом
UPDATE cards SET due_date = CURRENT_DATE - INTERVAL '15 days' WHERE id IN (c1_1, c1_2);
UPDATE cards SET due_date = CURRENT_DATE - INTERVAL '16 days' WHERE id IN (c1_3, c1_4);
UPDATE cards SET due_date = CURRENT_DATE - INTERVAL '17 days' WHERE id = c1_5;
UPDATE cards SET due_date = CURRENT_DATE - INTERVAL '14 days' WHERE id = c1_6;

-- Спринт 2 — "К выполнению" / "В уточнении" — далеко
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '12 days' WHERE id = c2_td1;
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '14 days' WHERE id = c2_td2;
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '10 days' WHERE id = c2_rf1;
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '9 days'  WHERE id = c2_rf2;

-- Спринт 2 — горящие (≤ 3 дней → красные на демо)
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '1 day'  WHERE id = c2_wp1;  -- URGENT
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '2 days' WHERE id = c2_wp2;  -- URGENT
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '3 days' WHERE id = c2_rt1;  -- URGENT
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '2 days' WHERE id = c2_ts1;  -- URGENT

-- Спринт 2 — не срочные
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '5 days' WHERE id = c2_rt2;
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '6 days' WHERE id = c2_ts2;
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '4 days' WHERE id = c2_mg1;
UPDATE cards SET due_date = CURRENT_DATE + INTERVAL '7 days' WHERE id = c2_mg2;
UPDATE cards SET due_date = CURRENT_DATE - INTERVAL '2 days' WHERE id = c2_dn1;
UPDATE cards SET due_date = CURRENT_DATE - INTERVAL '1 day'  WHERE id = c2_dn2;

-- ════════════════════════════════════════════════════════════════
-- 2. ВТОРАЯ ДОСКА: Мобильное приложение
-- ════════════════════════════════════════════════════════════════

INSERT INTO boards (id, name, description, owner_id) VALUES
    (b2, 'Мобильное приложение',
     'Кросс-платформенное мобильное приложение (iOS + Android)', u_anna)
ON CONFLICT (id) DO NOTHING;

-- Участники — другое распределение ролей
INSERT INTO board_members (id, board_id, user_id, role) VALUES
    (gen_random_uuid(), b2, u_anna,    'OWNER'),
    (gen_random_uuid(), b2, u_ivan,    'EDITOR'),
    (gen_random_uuid(), b2, u_elena,   'DEVELOPER'),
    (gen_random_uuid(), b2, u_aleksey, 'DEVELOPER'),
    (gen_random_uuid(), b2, u_olga,    'TESTER'),
    (gen_random_uuid(), b2, u_sergey,  'VIEWER')
ON CONFLICT (board_id, user_id) DO NOTHING;

-- Колонки (5 колонок — проще, чем Scrum-доска)
INSERT INTO board_columns (id, board_id, name, position, wip_limit) VALUES
    (b2_todo,   b2, 'К выполнению',   1.0, NULL),
    (b2_wip,    b2, 'В работе',        2.0, 4),
    (b2_review, b2, 'Code Review',     3.0, 2),
    (b2_test,   b2, 'На тестировании', 4.0, 3),
    (b2_done,   b2, 'Готово',           5.0, NULL)
ON CONFLICT (id) DO NOTHING;

-- Метки
INSERT INTO labels (id, board_id, name, color) VALUES
    (b2_l_ios,  b2, 'iOS',         '#3b82f6'),
    (b2_l_and,  b2, 'Android',     '#22c55e'),
    (b2_l_ux,   b2, 'UX/UI',       '#8b5cf6'),
    (b2_l_bug,  b2, 'Bug',         '#ef4444'),
    (b2_l_perf, b2, 'Performance', '#f59e0b')
ON CONFLICT (id) DO NOTHING;

-- Спринты
INSERT INTO sprints (id, board_id, name, goal, start_date, end_date, status) VALUES
    (b2_s1, b2, 'Спринт 1',
     'Онбординг, авторизация и главный экран',
     CURRENT_DATE - INTERVAL '21 days',
     CURRENT_DATE - INTERVAL '7 days',
     'COMPLETED'),
    (b2_s2, b2, 'Спринт 2',
     'Профиль, уведомления и оффлайн-режим',
     CURRENT_DATE - INTERVAL '3 days',
     CURRENT_DATE + INTERVAL '11 days',
     'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- ── Спринт 1 (все в "Готово") ───────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b2_c1_1, b2_done, 'Экран онбординга',
     'Три слайда с описанием возможностей. Пропуск и запоминание выбора.',
     1.0, 'HIGH', CURRENT_DATE - INTERVAL '8 days',
     u_elena, u_olga, u_anna, 5, b2_s1),

    (b2_c1_2, b2_done, 'Авторизация через OAuth2',
     'Вход через Google и Apple ID. Хранение токена в Keychain/Keystore.',
     2.0, 'HIGH', CURRENT_DATE - INTERVAL '9 days',
     u_aleksey, u_olga, u_anna, 8, b2_s1),

    (b2_c1_3, b2_done, 'Главный экран с лентой',
     'Загрузка последних 20 событий, бесконечный скролл, pull-to-refresh.',
     3.0, 'MEDIUM', CURRENT_DATE - INTERVAL '8 days',
     u_elena, u_olga, u_anna, 5, b2_s1),

    (b2_c1_4, b2_done, 'Bottom navigation bar',
     'Нижняя навигация: Лента, Поиск, Уведомления, Профиль.',
     4.0, 'MEDIUM', CURRENT_DATE - INTERVAL '7 days',
     u_aleksey, u_olga, u_anna, 3, b2_s1)
ON CONFLICT (id) DO NOTHING;

-- ── Спринт 2: К выполнению ──────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b2_c2_td1, b2_todo, 'Тёмная тема',
     'Поддержка системной тёмной темы. Все экраны должны корректно отображаться.',
     1.0, 'LOW', CURRENT_DATE + INTERVAL '9 days',
     NULL, NULL, u_anna, 3, b2_s2),

    (b2_c2_td2, b2_todo, 'Биометрическая аутентификация',
     'Face ID и Touch ID для быстрого входа. Fallback на PIN-код.',
     2.0, 'MEDIUM', CURRENT_DATE + INTERVAL '8 days',
     NULL, NULL, u_anna, 5, b2_s2)
ON CONFLICT (id) DO NOTHING;

-- ── Спринт 2: В работе (одна URGENT) ────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b2_c2_wp1, b2_wip, 'Экран профиля пользователя',
     'Аватар, имя, статистика активности. Редактирование профиля.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '1 day',
     u_elena, u_olga, u_anna, 5, b2_s2),

    (b2_c2_wp2, b2_wip, 'Push-уведомления (FCM/APNs)',
     'Подписка на темы, обработка foreground/background уведомлений.',
     2.0, 'HIGH', CURRENT_DATE + INTERVAL '5 days',
     u_aleksey, u_olga, u_anna, 8, b2_s2)
ON CONFLICT (id) DO NOTHING;

-- ── Спринт 2: Code Review (URGENT) ──────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b2_c2_rv1, b2_review, 'Оффлайн-кеширование данных',
     'Room + Flow для реактивного обновления. TTL для кеша.',
     1.0, 'HIGH', CURRENT_DATE + INTERVAL '2 days',
     u_elena, u_olga, u_anna, 8, b2_s2)
ON CONFLICT (id) DO NOTHING;

-- ── Спринт 2: На тестировании ────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b2_c2_ts1, b2_test, 'Поиск по контенту',
     'Полнотекстовый поиск с подсветкой совпадений. История поиска.',
     1.0, 'MEDIUM', CURRENT_DATE + INTERVAL '5 days',
     u_aleksey, u_olga, u_anna, 5, b2_s2),

    (b2_c2_ts2, b2_test, 'Экран уведомлений',
     'Список уведомлений с группировкой по дате. Отметка прочитанного.',
     2.0, 'MEDIUM', CURRENT_DATE + INTERVAL '6 days',
     u_elena, u_olga, u_anna, 3, b2_s2)
ON CONFLICT (id) DO NOTHING;

-- ── Спринт 2: Готово ─────────────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority, due_date,
                   assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (b2_c2_dn1, b2_done, 'Исправить краш при повороте экрана',
     'SavedInstanceState не сохранялся во Fragment. Исправлен кейс с backstack.',
     5.0, 'HIGH', CURRENT_DATE - INTERVAL '1 day',
     u_aleksey, u_olga, u_anna, 2, b2_s2)
ON CONFLICT (id) DO NOTHING;

-- ── Метки карточек ───────────────────────────────────────────────
INSERT INTO card_labels (card_id, label_id) VALUES
    (b2_c1_1, b2_l_ux),  (b2_c1_1, b2_l_ios),  (b2_c1_1, b2_l_and),
    (b2_c1_2, b2_l_ios),  (b2_c1_2, b2_l_and),
    (b2_c1_3, b2_l_ios),  (b2_c1_3, b2_l_and),
    (b2_c1_4, b2_l_ux),   (b2_c1_4, b2_l_ios),  (b2_c1_4, b2_l_and),
    (b2_c2_td1, b2_l_ux),
    (b2_c2_td2, b2_l_ios), (b2_c2_td2, b2_l_and),
    (b2_c2_wp1, b2_l_ux),  (b2_c2_wp1, b2_l_ios), (b2_c2_wp1, b2_l_and),
    (b2_c2_wp2, b2_l_ios), (b2_c2_wp2, b2_l_and),
    (b2_c2_rv1, b2_l_ios), (b2_c2_rv1, b2_l_and), (b2_c2_rv1, b2_l_perf),
    (b2_c2_ts1, b2_l_ios), (b2_c2_ts1, b2_l_and),
    (b2_c2_ts2, b2_l_ux),  (b2_c2_ts2, b2_l_ios), (b2_c2_ts2, b2_l_and),
    (b2_c2_dn1, b2_l_bug)
ON CONFLICT DO NOTHING;

-- ── Комментарии ──────────────────────────────────────────────────
INSERT INTO comments (id, card_id, author_id, text, created_at) VALUES
    (gen_random_uuid(), b2_c1_2, u_olga,
     'OAuth2 протестирован на iOS 17 и Android 14. Работает корректно.',
     now() - INTERVAL '8 days'),
    (gen_random_uuid(), b2_c1_3, u_elena,
     'Pull-to-refresh добавлен, бесконечный скролл работает до 200 элементов.',
     now() - INTERVAL '9 days'),

    (gen_random_uuid(), b2_c2_wp1, u_elena,
     'Экран готов, жду ревью.',
     now() - INTERVAL '3 hours'),
    (gen_random_uuid(), b2_c2_wp1, u_anna,
     'Горит! Нужно сдать до конца дня.',
     now() - INTERVAL '1 hour'),

    (gen_random_uuid(), b2_c2_rv1, u_elena,
     'Реализовал Room + Flow для реактивного обновления.',
     now() - INTERVAL '5 hours'),
    (gen_random_uuid(), b2_c2_rv1, u_ivan,
     'На ревью: добавь TTL для кеша — иначе устаревшие данные при офлайне.',
     now() - INTERVAL '2 hours'),

    (gen_random_uuid(), b2_c2_dn1, u_olga,
     'Краш воспроизводится только на Android 12 и ниже. Проверила на 6 устройствах.',
     now() - INTERVAL '2 days'),
    (gen_random_uuid(), b2_c2_dn1, u_aleksey,
     'Исправлено. Проблема была в Fragment transaction после onSaveInstanceState.',
     now() - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;

END $$;

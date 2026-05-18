-- V7: backlog cards for both demo boards (sprint IS NULL)

DO $$
DECLARE
    u_ivan    uuid := '11111111-0000-0000-0000-000000000001';
    u_anna    uuid := '11111111-0000-0000-0000-000000000002';
    u_petr    uuid := '11111111-0000-0000-0000-000000000003';
    u_elena   uuid := '11111111-0000-0000-0000-000000000004';
    u_sergey  uuid := '11111111-0000-0000-0000-000000000005';
    u_olga    uuid := '11111111-0000-0000-0000-000000000006';

    -- Доска 1: Demo Kanban
    c_todo    uuid := '33333333-0000-0000-0000-000000000001';
    c_refine  uuid := '33333333-0000-0000-0000-000000000002';
    l_back    uuid := '55555555-0000-0000-0000-000000000001';
    l_front   uuid := '55555555-0000-0000-0000-000000000002';
    l_bug     uuid := '55555555-0000-0000-0000-000000000003';
    l_api     uuid := '55555555-0000-0000-0000-000000000004';
    l_tests   uuid := '55555555-0000-0000-0000-000000000005';

    -- Доска 2: Мобильное приложение
    b2_todo   uuid := '33333333-0000-0000-0000-000000000011';
    b2_l_ios  uuid := '55555555-0000-0000-0000-000000000011';
    b2_l_and  uuid := '55555555-0000-0000-0000-000000000012';
    b2_l_ux   uuid := '55555555-0000-0000-0000-000000000013';
    b2_l_bug  uuid := '55555555-0000-0000-0000-000000000014';
    b2_l_perf uuid := '55555555-0000-0000-0000-000000000015';

    -- Backlog карточки — Demo Kanban
    bl1  uuid := '99999999-0000-0000-0000-000000000001';
    bl2  uuid := '99999999-0000-0000-0000-000000000002';
    bl3  uuid := '99999999-0000-0000-0000-000000000003';
    bl4  uuid := '99999999-0000-0000-0000-000000000004';
    bl5  uuid := '99999999-0000-0000-0000-000000000005';

    -- Backlog карточки — Мобильное приложение
    bl6  uuid := '99999999-0000-0000-0000-000000000006';
    bl7  uuid := '99999999-0000-0000-0000-000000000007';
    bl8  uuid := '99999999-0000-0000-0000-000000000008';
    bl9  uuid := '99999999-0000-0000-0000-000000000009';

BEGIN

-- ─────────────────────────────────────────────
-- Бэклог Demo Kanban
-- ─────────────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority,
                   due_date, assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (bl1, c_todo,
     'Поддержка markdown в описании карточки',
     'Рендерить описание карточки как markdown: заголовки, списки, ссылки, код.',
     10.0, 'MEDIUM', NULL, NULL, NULL, u_ivan, 5, NULL),

    (bl2, c_todo,
     'Права доступа на уровне колонки',
     'Разрешить владельцу ограничивать, кто может перемещать карточки в конкретную колонку.',
     11.0, 'LOW', NULL, NULL, NULL, u_ivan, 8, NULL),

    (bl3, c_todo,
     'Архив завершённых досок',
     'Возможность архивировать доску — скрывать из списка, но сохранять данные.',
     12.0, 'LOW', NULL, NULL, NULL, u_anna, 3, NULL),

    (bl4, c_refine,
     'Прикрепление файлов к карточке',
     'Загрузка изображений и документов. Хранение в S3-совместимом хранилище.',
     10.0, 'MEDIUM', NULL, u_petr, NULL, u_anna, 8, NULL),

    (bl5, c_refine,
     'Повторяющиеся задачи (рекуррентность)',
     'Карточка автоматически пересоздаётся по расписанию: ежедневно, еженедельно, ежемесячно.',
     11.0, 'LOW', NULL, NULL, NULL, u_ivan, 5, NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO card_labels (card_id, label_id) VALUES
    (bl1, l_front),
    (bl2, l_back), (bl2, l_api),
    (bl3, l_back),
    (bl4, l_back), (bl4, l_api),
    (bl5, l_back)
ON CONFLICT DO NOTHING;

-- ─────────────────────────────────────────────
-- Бэклог Мобильное приложение
-- ─────────────────────────────────────────────
INSERT INTO cards (id, column_id, title, description, position, priority,
                   due_date, assignee_id, tester_id, created_by, story_points, sprint_id) VALUES
    (bl6, b2_todo,
     'Виджет для главного экрана (iOS/Android)',
     'Home screen widget с последними уведомлениями и быстрым переходом в приложение.',
     10.0, 'LOW', NULL, NULL, NULL, u_anna, 8, NULL),

    (bl7, b2_todo,
     'Интеграция с Apple Watch',
     'Отображение уведомлений и счётчиков на циферблате Apple Watch.',
     11.0, 'LOW', NULL, NULL, NULL, u_anna, 13, NULL),

    (bl8, b2_todo,
     'Локализация: английский язык',
     'Добавить en-локаль для всех экранов. Переключение языка в настройках.',
     12.0, 'MEDIUM', NULL, u_elena, NULL, u_anna, 5, NULL),

    (bl9, b2_todo,
     'Аналитика и отчёты об использовании',
     'Интеграция Firebase Analytics. Отслеживание ключевых событий (onboarding, покупки).',
     13.0, 'MEDIUM', NULL, NULL, NULL, u_anna, 5, NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO card_labels (card_id, label_id) VALUES
    (bl6, b2_l_ios), (bl6, b2_l_and), (bl6, b2_l_ux),
    (bl7, b2_l_ios),
    (bl8, b2_l_ios), (bl8, b2_l_and),
    (bl9, b2_l_ios), (bl9, b2_l_and), (bl9, b2_l_perf)
ON CONFLICT DO NOTHING;

END $$;

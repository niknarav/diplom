-- Demo seed data (profile: demo)
-- Passwords are BCrypt hashes of "demo123"

INSERT INTO users (id, username, email, password, display_name, role)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'demo1', 'demo1@test.com',
     '$2a$10$jpa0czFanTx.juoNq6LyKOSrSsCi2neJx71exgCOUBTiqJJg0Dc3G', 'Demo User 1', 'USER'),
    ('22222222-2222-2222-2222-222222222222', 'demo2', 'demo2@test.com',
     '$2a$10$jpa0czFanTx.juoNq6LyKOSrSsCi2neJx71exgCOUBTiqJJg0Dc3G', 'Demo User 2', 'USER');

INSERT INTO boards (id, name, description, owner_id)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Демо-проект',
     'Демонстрационная доска для ознакомления с функциями', '11111111-1111-1111-1111-111111111111');

INSERT INTO board_members (board_id, user_id, role)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '11111111-1111-1111-1111-111111111111', 'OWNER'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '22222222-2222-2222-2222-222222222222', 'EDITOR');

INSERT INTO board_columns (id, board_id, name, position)
VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'To Do', 1.0),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'In Progress', 2.0),
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Done', 3.0);

INSERT INTO labels (id, board_id, name, color)
VALUES
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Backend', '#3B82F6'),
    ('ffffffff-ffff-ffff-ffff-ffffffffffff', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Frontend', '#10B981'),
    ('00000000-0000-0000-aaaa-000000000001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Bug', '#EF4444');

INSERT INTO cards (id, column_id, title, description, position, priority, created_by)
VALUES
    ('10000000-0000-0000-0000-000000000001', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
     'Настроить CI/CD', 'Настроить GitHub Actions для автоматической сборки и деплоя', 1.0, 'HIGH',
     '11111111-1111-1111-1111-111111111111'),
    ('10000000-0000-0000-0000-000000000002', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
     'Написать документацию API', 'Добавить OpenAPI описание для всех эндпоинтов', 2.0, 'MEDIUM',
     '11111111-1111-1111-1111-111111111111'),
    ('10000000-0000-0000-0000-000000000003', 'cccccccc-cccc-cccc-cccc-cccccccccccc',
     'Реализовать аутентификацию', 'JWT-аутентификация с refresh-токенами', 1.0, 'CRITICAL',
     '11111111-1111-1111-1111-111111111111'),
    ('10000000-0000-0000-0000-000000000004', 'cccccccc-cccc-cccc-cccc-cccccccccccc',
     'Drag-n-drop карточек', 'Перемещение карточек между колонками', 2.0, 'HIGH',
     '22222222-2222-2222-2222-222222222222'),
    ('10000000-0000-0000-0000-000000000005', 'dddddddd-dddd-dddd-dddd-dddddddddddd',
     'Инициализация проекта', 'Создание базовой структуры проекта и настройка зависимостей', 1.0, 'LOW',
     '11111111-1111-1111-1111-111111111111'),
    ('10000000-0000-0000-0000-000000000006', 'dddddddd-dddd-dddd-dddd-dddddddddddd',
     'Проектирование БД', 'Создание схемы базы данных и Flyway-миграций', 2.0, 'HIGH',
     '11111111-1111-1111-1111-111111111111'),
    ('10000000-0000-0000-0000-000000000007', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
     'Исправить баг с позициями', 'При перемещении карточки позиция не обновляется корректно', 3.0, 'CRITICAL',
     '22222222-2222-2222-2222-222222222222');

INSERT INTO card_labels (card_id, label_id)
VALUES
    ('10000000-0000-0000-0000-000000000001', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee'),
    ('10000000-0000-0000-0000-000000000002', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee'),
    ('10000000-0000-0000-0000-000000000002', 'ffffffff-ffff-ffff-ffff-ffffffffffff'),
    ('10000000-0000-0000-0000-000000000003', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee'),
    ('10000000-0000-0000-0000-000000000004', 'ffffffff-ffff-ffff-ffff-ffffffffffff'),
    ('10000000-0000-0000-0000-000000000007', '00000000-0000-0000-aaaa-000000000001');

INSERT INTO comments (card_id, author_id, text)
VALUES
    ('10000000-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111',
     'Реализован базовый flow. Нужно добавить rotation refresh-токенов.'),
    ('10000000-0000-0000-0000-000000000003', '22222222-2222-2222-2222-222222222222',
     'Rotation уже добавлен, можно переносить в Done.'),
    ('10000000-0000-0000-0000-000000000007', '11111111-1111-1111-1111-111111111111',
     'Воспроизводится на Firefox, в Chrome всё работает нормально.'),
    ('10000000-0000-0000-0000-000000000004', '22222222-2222-2222-2222-222222222222',
     'Используем fractional indexing — не нужно пересчитывать все позиции.');

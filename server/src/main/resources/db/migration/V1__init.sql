-- Users
CREATE TABLE users (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    username    varchar(30) NOT NULL UNIQUE,
    email       varchar(255) NOT NULL UNIQUE,
    password    varchar(255) NOT NULL,
    display_name varchar(50) NOT NULL,
    avatar_url  varchar(500),
    role        varchar(20) NOT NULL DEFAULT 'USER',
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_users_username ON users (username);
CREATE INDEX idx_users_email ON users (email);

-- Refresh tokens
CREATE TABLE refresh_tokens (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    token       varchar(500) NOT NULL UNIQUE,
    user_id     uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    expires_at  timestamptz NOT NULL,
    revoked     boolean     NOT NULL DEFAULT false,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_token ON refresh_tokens (token);

-- Boards
CREATE TABLE boards (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    name        varchar(100) NOT NULL,
    description varchar(500),
    owner_id    uuid        NOT NULL REFERENCES users (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);

-- Board members
CREATE TABLE board_members (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id    uuid        NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    user_id     uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role        varchar(20) NOT NULL,
    joined_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (board_id, user_id)
);

-- Board columns
CREATE TABLE board_columns (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id    uuid        NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    name        varchar(50) NOT NULL,
    position    double precision NOT NULL,
    wip_limit   integer,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_board_columns_board_position ON board_columns (board_id, position);

-- Labels
CREATE TABLE labels (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id    uuid        NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    name        varchar(30) NOT NULL,
    color       varchar(7)  NOT NULL,
    UNIQUE (board_id, name)
);

-- Cards
CREATE TABLE cards (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    column_id   uuid        NOT NULL REFERENCES board_columns (id) ON DELETE CASCADE,
    title       varchar(200) NOT NULL,
    description varchar(5000),
    position    double precision NOT NULL,
    priority    varchar(20) NOT NULL DEFAULT 'MEDIUM',
    due_date    date,
    assignee_id uuid        REFERENCES users (id),
    created_by  uuid        NOT NULL REFERENCES users (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    version     bigint      NOT NULL DEFAULT 0
);

CREATE INDEX idx_cards_column_position ON cards (column_id, position);

-- Card labels join table
CREATE TABLE card_labels (
    card_id     uuid NOT NULL REFERENCES cards (id) ON DELETE CASCADE,
    label_id    uuid NOT NULL REFERENCES labels (id) ON DELETE CASCADE,
    PRIMARY KEY (card_id, label_id)
);

-- Comments
CREATE TABLE comments (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    card_id     uuid        NOT NULL REFERENCES cards (id) ON DELETE CASCADE,
    author_id   uuid        NOT NULL REFERENCES users (id),
    text        varchar(2000) NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    edited_at   timestamptz
);

CREATE INDEX idx_comments_card_created ON comments (card_id, created_at);

-- Activities
CREATE TABLE activities (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id    uuid        NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    user_id     uuid        NOT NULL REFERENCES users (id),
    action      varchar(30) NOT NULL,
    target_type varchar(20) NOT NULL,
    target_id   uuid        NOT NULL,
    details     varchar(1000),
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_activities_board_created ON activities (board_id, created_at);

-- Sprints
CREATE TABLE sprints (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id    uuid        NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    name        varchar(100) NOT NULL,
    goal        varchar(1000),
    start_date  date,
    end_date    date,
    status      varchar(20) NOT NULL DEFAULT 'PLANNING',
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_sprints_board ON sprints (board_id);

-- Scrum fields on cards
ALTER TABLE cards ADD COLUMN story_points integer;
ALTER TABLE cards ADD COLUMN sprint_id uuid REFERENCES sprints (id) ON DELETE SET NULL;

CREATE INDEX idx_cards_sprint ON cards (sprint_id);

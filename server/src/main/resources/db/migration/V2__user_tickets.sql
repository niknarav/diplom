CREATE TABLE user_tickets (
    id           uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    type         varchar(20)  NOT NULL,
    username     varchar(100) NOT NULL,
    contact_info varchar(200),
    comment      varchar(1000),
    status       varchar(20)  NOT NULL DEFAULT 'PENDING',
    created_at   timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_user_tickets_status ON user_tickets (status);

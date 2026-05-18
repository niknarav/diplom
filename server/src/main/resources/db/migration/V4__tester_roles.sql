-- Add tester field to cards
ALTER TABLE cards ADD COLUMN tester_id uuid REFERENCES users (id);

CREATE INDEX idx_cards_tester ON cards (tester_id);

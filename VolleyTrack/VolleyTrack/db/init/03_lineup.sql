BEGIN;
ALTER TABLE match_players
    ADD COLUMN zone INT CHECK (zone BETWEEN 1 AND 6),
    ADD COLUMN captain BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN reception_perfect INT CHECK (reception_perfect >= 0),
    ADD COLUMN reception_good INT CHECK (reception_good >= 0),
    ADD COLUMN reception_poor INT CHECK (reception_poor >= 0),
    ADD COLUMN reception_errors INT CHECK (reception_errors >= 0),
    ADD COLUMN assists INT CHECK (assists >= 0);
COMMIT;

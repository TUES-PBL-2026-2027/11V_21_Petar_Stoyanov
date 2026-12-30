BEGIN;
ALTER TABLE teams DROP CONSTRAINT teams_age_group_check;
ALTER TABLE teams ADD CONSTRAINT teams_age_group_check
    CHECK (age_group IN ('U12','U14','U16','U18','U20','U21','SENIOR'));
CREATE TABLE matches (
    id SERIAL PRIMARY KEY,
    team_id INT NOT NULL REFERENCES teams (id),
    opponent VARCHAR(100) NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    home BOOLEAN NOT NULL,
    status VARCHAR(12) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN
        ('SCHEDULED','POSTPONED','PLAYED','FORFEIT_LOSS','FORFEIT_WIN'))
);
CREATE TABLE match_sets (
    match_id INT NOT NULL REFERENCES matches (id),
    set_number INT NOT NULL CHECK (set_number BETWEEN 1 AND 5),
    our_points INT NOT NULL CHECK (our_points >= 0),
    their_points INT NOT NULL CHECK (their_points >= 0),
    PRIMARY KEY (match_id, set_number)
);
CREATE TABLE match_players (
    match_id INT NOT NULL REFERENCES matches (id),
    player_id INT NOT NULL REFERENCES players (id),
    availability VARCHAR(9) NOT NULL CHECK (availability IN ('AVAILABLE','SICK','INJURED','ABSENT')),
    selected BOOLEAN NOT NULL DEFAULT FALSE,
    serves INT CHECK (serves >= 0), serve_aces INT CHECK (serve_aces >= 0),
    serve_errors INT CHECK (serve_errors >= 0), attacks INT CHECK (attacks >= 0),
    attack_kills INT CHECK (attack_kills >= 0), attack_errors INT CHECK (attack_errors >= 0),
    blocks INT CHECK (blocks >= 0), digs INT CHECK (digs >= 0),
    PRIMARY KEY (match_id, player_id)
);
COMMIT;

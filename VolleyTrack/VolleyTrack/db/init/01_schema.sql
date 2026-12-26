CREATE TABLE users (
    id            SERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('ADMIN', 'COACH', 'PLAYER'))
);

CREATE TABLE players (
    id            SERIAL PRIMARY KEY,
    user_id       INT NOT NULL UNIQUE REFERENCES users (id),
    first_name    VARCHAR(50) NOT NULL,
    last_name     VARCHAR(50) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender        VARCHAR(5) NOT NULL CHECK (gender IN ('MEN', 'WOMEN'))
);

CREATE TABLE coaches (
    id         SERIAL PRIMARY KEY,
    user_id    INT NOT NULL UNIQUE REFERENCES users (id),
    first_name VARCHAR(50) NOT NULL,
    last_name  VARCHAR(50) NOT NULL
);

CREATE TABLE teams (
    id        SERIAL PRIMARY KEY,
    name      VARCHAR(100) NOT NULL UNIQUE,
    gender    VARCHAR(5)  NOT NULL CHECK (gender IN ('MEN', 'WOMEN', 'MIXED')),
    age_group VARCHAR(6)  CHECK (age_group IN ('U16', 'U18', 'U20', 'U21', 'SENIOR')),
    level     VARCHAR(11) NOT NULL CHECK (level IN ('BEGINNER', 'COMPETITIVE')),
    active    BOOLEAN NOT NULL DEFAULT TRUE,
    -- Only beginner squads may be mixed or have no age group
    CHECK (level = 'BEGINNER' OR (gender <> 'MIXED' AND age_group IS NOT NULL))
);

CREATE TABLE team_players (
    team_id       INT NOT NULL REFERENCES teams (id),
    player_id     INT NOT NULL REFERENCES players (id),
    position      VARCHAR(14) CHECK (position IN
                  ('SETTER', 'OPPOSITE', 'OUTSIDE_HITTER', 'MIDDLE_BLOCKER', 'LIBERO')),
    jersey_number INT NOT NULL CHECK (jersey_number BETWEEN 1 AND 99),
    joined_on     DATE NOT NULL DEFAULT CURRENT_DATE,
    left_on       DATE CHECK (left_on >= joined_on),
    PRIMARY KEY (team_id, player_id)
);

-- A jersey number is unique among the current members of a squad
CREATE UNIQUE INDEX uq_active_jersey ON team_players (team_id, jersey_number)
    WHERE left_on IS NULL;

CREATE TABLE team_coaches (
    team_id        INT NOT NULL REFERENCES teams (id),
    coach_id       INT NOT NULL REFERENCES coaches (id),
    assigned_from  DATE NOT NULL DEFAULT CURRENT_DATE,
    assigned_until DATE CHECK (assigned_until >= assigned_from),
    PRIMARY KEY (team_id, coach_id)
);

CREATE TABLE training_sessions (
    id               SERIAL PRIMARY KEY,
    team_id          INT NOT NULL REFERENCES teams (id),
    coach_id         INT NOT NULL REFERENCES coaches (id),
    starts_at        TIMESTAMP NOT NULL,
    duration_minutes INT NOT NULL CHECK (duration_minutes > 0),
    intensity        INT NOT NULL CHECK (intensity BETWEEN 1 AND 10)
);

CREATE TABLE exercises (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    category    VARCHAR(10) NOT NULL CHECK (category IN
                ('SERVE', 'ATTACK', 'BLOCK', 'DEFENSE', 'SETTING', 'RECEPTION', 'FITNESS', 'GAME')),
    difficulty  INT NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    description TEXT
);

CREATE TABLE session_exercises (
    session_id       INT NOT NULL REFERENCES training_sessions (id) ON DELETE CASCADE,
    sequence_number  INT NOT NULL CHECK (sequence_number > 0),
    exercise_id      INT NOT NULL REFERENCES exercises (id),
    planned_duration INT NOT NULL CHECK (planned_duration > 0),
    PRIMARY KEY (session_id, sequence_number)
);

CREATE TABLE attendance (
    session_id INT NOT NULL REFERENCES training_sessions (id),
    player_id  INT NOT NULL REFERENCES players (id),
    status     VARCHAR(7) NOT NULL CHECK (status IN ('PRESENT', 'LATE', 'ABSENT', 'EXCUSED')),
    PRIMARY KEY (session_id, player_id)
);

CREATE TABLE player_statistics (
    session_id           INT NOT NULL,
    player_id            INT NOT NULL,
    recorded_by_coach_id INT NOT NULL REFERENCES coaches (id),
    serves               INT NOT NULL DEFAULT 0 CHECK (serves >= 0),
    serve_aces           INT NOT NULL DEFAULT 0 CHECK (serve_aces >= 0),
    serve_errors         INT NOT NULL DEFAULT 0 CHECK (serve_errors >= 0),
    attacks              INT NOT NULL DEFAULT 0 CHECK (attacks >= 0),
    attack_kills         INT NOT NULL DEFAULT 0 CHECK (attack_kills >= 0),
    attack_errors        INT NOT NULL DEFAULT 0 CHECK (attack_errors >= 0),
    blocks               INT NOT NULL DEFAULT 0 CHECK (blocks >= 0),
    digs                 INT NOT NULL DEFAULT 0 CHECK (digs >= 0),
    PRIMARY KEY (session_id, player_id),
    FOREIGN KEY (session_id, player_id) REFERENCES attendance (session_id, player_id),
    CHECK (serve_aces + serve_errors <= serves),
    CHECK (attack_kills + attack_errors <= attacks)
);

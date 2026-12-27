-- Krikbuzz Live schema (PostgreSQL). Safe to run more than once.
CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(60)  NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('FAN', 'ADMIN')),
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS matches (
    id          VARCHAR(40)  PRIMARY KEY,
    title       VARCHAR(120) NOT NULL,
    team_a      VARCHAR(60)  NOT NULL,
    team_b      VARCHAR(60)  NOT NULL,
    venue       VARCHAR(120) NOT NULL,
    status      VARCHAR(12)  NOT NULL CHECK (status IN ('UPCOMING', 'LIVE', 'COMPLETED')),
    overs_limit INT          NOT NULL CHECK (overs_limit BETWEEN 1 AND 50),
    last_seq    BIGINT       NOT NULL DEFAULT 0,
    reset_seq   BIGINT       NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS players (
    id            BIGINT      PRIMARY KEY,
    match_id      VARCHAR(40) NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    team_index    INT         NOT NULL CHECK (team_index IN (0, 1)),
    batting_order INT         NOT NULL,
    name          VARCHAR(60) NOT NULL,
    bowler        BOOLEAN     NOT NULL,
    UNIQUE (match_id, team_index, batting_order)
);

CREATE TABLE IF NOT EXISTS balls (
    id                BIGSERIAL PRIMARY KEY,
    match_id          VARCHAR(40) NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    seq               BIGINT      NOT NULL,
    innings           INT         NOT NULL,
    over_no           INT         NOT NULL,
    ball_in_over      INT         NOT NULL,
    striker_id        BIGINT      NOT NULL REFERENCES players (id),
    non_striker_id    BIGINT      NOT NULL REFERENCES players (id),
    bowler_id         BIGINT      NOT NULL REFERENCES players (id),
    runs_bat          INT         NOT NULL CHECK (runs_bat BETWEEN 0 AND 6),
    extra_type        VARCHAR(10) NOT NULL,
    extra_runs        INT         NOT NULL CHECK (extra_runs >= 0),
    wicket_type       VARCHAR(10) NOT NULL,
    non_striker_out   BOOLEAN     NOT NULL,
    dismissed_id      BIGINT      REFERENCES players (id),
    free_hit          BOOLEAN     NOT NULL,
    commentary        VARCHAR(500),
    commentary_source VARCHAR(10),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    -- One sequence number per match; this index also serves "balls since N".
    UNIQUE (match_id, seq)
);

CREATE TABLE IF NOT EXISTS predictions (
    id               BIGSERIAL PRIMARY KEY,
    match_id         VARCHAR(40) NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    user_id          BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    round_seq        BIGINT      NOT NULL,
    innings          INT         NOT NULL,
    over_no          INT         NOT NULL,
    bucket           VARCHAR(5)  NOT NULL CHECK (bucket IN ('0-5', '6-10', '11+')),
    points           INT         NOT NULL DEFAULT 0,
    settled          BOOLEAN     NOT NULL DEFAULT FALSE,
    actual_runs      INT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    -- Database-level duplicate protection.
    UNIQUE (user_id, match_id, round_seq, innings, over_no)
);
CREATE INDEX IF NOT EXISTS idx_predictions_match ON predictions (match_id, innings, settled);

CREATE TABLE IF NOT EXISTS chat_messages (
    id         BIGSERIAL PRIMARY KEY,
    match_id   VARCHAR(40)  NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    username   VARCHAR(60)  NOT NULL,
    message    VARCHAR(280) NOT NULL,
    hidden     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_chat_match ON chat_messages (match_id, id);

-- Three factual highlights per finished innings. Kept when the demo starts a new round.
CREATE TABLE IF NOT EXISTS innings_summaries (
    match_id     VARCHAR(40)  NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    round_seq    BIGINT       NOT NULL,
    innings      INT          NOT NULL,
    batting_team VARCHAR(60)  NOT NULL,
    highlight_1  VARCHAR(200) NOT NULL,
    highlight_2  VARCHAR(200) NOT NULL,
    highlight_3  VARCHAR(200) NOT NULL,
    source       VARCHAR(10)  NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (match_id, round_seq, innings)
);

-- Per-user recently viewed opportunities. Replaces browser-local storage.

CREATE TABLE recently_viewed (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    opportunity_id BIGINT      NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    viewed_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, opportunity_id)
);

CREATE INDEX idx_recently_viewed_user_time ON recently_viewed (user_id, viewed_at DESC);

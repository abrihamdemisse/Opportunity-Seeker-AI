-- Daily "For you" list per user. Rows for today are both the cached list and the set of
-- records already shown today, so a refresh can skip them.

CREATE TABLE for_you_daily (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    for_date       DATE        NOT NULL,
    opportunity_id BIGINT      NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    position       INTEGER     NOT NULL,
    shown_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, for_date, opportunity_id)
);

CREATE INDEX idx_for_you_daily_user_date ON for_you_daily (user_id, for_date);

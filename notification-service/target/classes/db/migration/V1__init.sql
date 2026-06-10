CREATE TABLE notification_log (
    id          BIGSERIAL PRIMARY KEY,
    event_id    VARCHAR(80)  NOT NULL UNIQUE,   -- idempotency: one SMS per event
    msisdn      VARCHAR(20)  NOT NULL,
    message     VARCHAR(320) NOT NULL,
    channel     VARCHAR(10)  NOT NULL DEFAULT 'SMS',
    status      VARCHAR(20)  NOT NULL,          -- SENT, FAILED
    sent_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

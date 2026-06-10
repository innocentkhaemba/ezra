CREATE TABLE customer (
    id           BIGSERIAL PRIMARY KEY,
    full_name    VARCHAR(150) NOT NULL,
    msisdn       VARCHAR(20)  NOT NULL UNIQUE,   -- phone number for SMS
    email        VARCHAR(150),
    national_id  VARCHAR(40)  NOT NULL UNIQUE,
    status       VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

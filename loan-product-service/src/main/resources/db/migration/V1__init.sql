CREATE TABLE loan_product (
    id                   BIGSERIAL PRIMARY KEY,
    code                 VARCHAR(40)  NOT NULL UNIQUE,
    name                 VARCHAR(150) NOT NULL,
    interest_rate        NUMERIC(6,4) NOT NULL,        -- annual rate, e.g. 0.1800 = 18%
    term_months          INT          NOT NULL,
    min_amount           NUMERIC(19,2) NOT NULL,
    max_amount           NUMERIC(19,2) NOT NULL,
    repayment_frequency  VARCHAR(20)  NOT NULL DEFAULT 'MONTHLY',
    active               BOOLEAN      NOT NULL DEFAULT true,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE product_fee (
    id          BIGSERIAL PRIMARY KEY,
    product_id  BIGINT       NOT NULL REFERENCES loan_product(id) ON DELETE CASCADE,
    name        VARCHAR(80)  NOT NULL,
    fee_type    VARCHAR(20)  NOT NULL,        -- FLAT, PERCENT
    value       NUMERIC(19,4) NOT NULL
);

CREATE INDEX idx_fee_product ON product_fee (product_id);

-- A sample product to get started
INSERT INTO loan_product (code, name, interest_rate, term_months, min_amount, max_amount)
VALUES ('PERSONAL-12', 'Personal Loan 12m', 0.1800, 12, 1000.00, 500000.00);

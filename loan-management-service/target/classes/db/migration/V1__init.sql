CREATE TABLE loan (
    id                    BIGSERIAL PRIMARY KEY,
    customer_id           BIGINT       NOT NULL,
    product_id            BIGINT       NOT NULL,
    msisdn                VARCHAR(20)  NOT NULL,
    principal             NUMERIC(19,2) NOT NULL,
    interest_rate         NUMERIC(6,4) NOT NULL,
    term_months           INT          NOT NULL,
    currency              VARCHAR(3)   NOT NULL DEFAULT 'KES',
    status                VARCHAR(20)  NOT NULL,        -- BOOKED, APPROVED, DISBURSED, REPAYING, CLEARED
    outstanding_principal NUMERIC(19,2) NOT NULL DEFAULT 0,
    outstanding_interest  NUMERIC(19,2) NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    disbursed_at          TIMESTAMPTZ,
    cleared_at            TIMESTAMPTZ
);

CREATE TABLE repayment_schedule (
    id                  BIGSERIAL PRIMARY KEY,
    loan_id             BIGINT       NOT NULL REFERENCES loan(id) ON DELETE CASCADE,
    installment_number  INT          NOT NULL,
    due_date            DATE         NOT NULL,
    principal_due       NUMERIC(19,2) NOT NULL,
    interest_due        NUMERIC(19,2) NOT NULL,
    paid                BOOLEAN      NOT NULL DEFAULT false
);

CREATE INDEX idx_schedule_loan ON repayment_schedule (loan_id);

CREATE TABLE loan_transaction (
    id                BIGSERIAL PRIMARY KEY,
    loan_id           BIGINT       NOT NULL REFERENCES loan(id) ON DELETE CASCADE,
    type              VARCHAR(20)  NOT NULL,        -- DISBURSEMENT, PAYMENT
    amount            NUMERIC(19,2) NOT NULL,
    principal_portion NUMERIC(19,2) NOT NULL DEFAULT 0,
    interest_portion  NUMERIC(19,2) NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_txn_loan ON loan_transaction (loan_id);

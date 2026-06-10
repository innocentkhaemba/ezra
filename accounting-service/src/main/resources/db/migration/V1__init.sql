-- Chart of accounts
CREATE TABLE gl_account (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    type        VARCHAR(20)  NOT NULL,          -- ASSET, LIABILITY, EQUITY, INCOME, EXPENSE
    balance     NUMERIC(19,2) NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- A journal is a balanced set of entries for one business event
CREATE TABLE journal (
    id           BIGSERIAL PRIMARY KEY,
    reference    VARCHAR(80)  NOT NULL,          -- e.g. LoanDisbursed:42
    description  VARCHAR(255),
    source_event VARCHAR(80),                    -- event id that produced it (idempotency)
    posted_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_journal_source_event ON journal (source_event) WHERE source_event IS NOT NULL;

CREATE TABLE journal_entry (
    id           BIGSERIAL PRIMARY KEY,
    journal_id   BIGINT       NOT NULL REFERENCES journal(id),
    account_code VARCHAR(20)  NOT NULL REFERENCES gl_account(code),
    direction    VARCHAR(6)   NOT NULL,          -- DEBIT, CREDIT
    amount       NUMERIC(19,2) NOT NULL CHECK (amount > 0)
);

CREATE INDEX idx_entry_journal ON journal_entry (journal_id);

-- Posting rules: event type -> debit / credit account (config, not code)
CREATE TABLE posting_rule (
    id           BIGSERIAL PRIMARY KEY,
    event_type   VARCHAR(40)  NOT NULL UNIQUE,
    dr_code      VARCHAR(20)  NOT NULL REFERENCES gl_account(code),
    cr_code      VARCHAR(20)  NOT NULL REFERENCES gl_account(code)
);

-- Seed chart of accounts
INSERT INTO gl_account (code, name, type) VALUES
    ('1000', 'Cash / Bank',        'ASSET'),
    ('1100', 'Loan Receivable',    'ASSET'),
    ('4000', 'Interest Income',    'INCOME'),
    ('4100', 'Fee Income',         'INCOME');

-- Seed simple (single Dr / single Cr) posting rules
INSERT INTO posting_rule (event_type, dr_code, cr_code) VALUES
    ('LoanDisbursed', '1100', '1000'),   -- Dr Loan Receivable / Cr Cash
    ('FeeCharged',    '1100', '4100');   -- Dr Loan Receivable / Cr Fee Income

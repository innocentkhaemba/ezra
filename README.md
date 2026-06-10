# Tezza Loan Application

A simple loan-origination platform built as event-driven Spring Boot microservices.

## Services

| Service | Port | Responsibility |
|---------|------|----------------|
| **customer-service** | 8081 | Customer onboarding (CRUD), incl. per-customer loan limit. Emits `CustomerRegistered`. |
| **loan-product-service** | 8082 | Loan product configuration (CRUD): rates, term, amounts, fees. |
| **accounting-service** | 8083 | General ledger: GL accounts, journals, journal-entries. Consumes loan events and derives balanced double-entry journals. |
| **loan-management-service** | 8084 | Core engine: apply (eligibility check + auto-disburse or decline), repay and clear loans. Emits lifecycle events. |
| **notification-service** | 8085 | Sends SMS for registration, booking, disbursement and payments. |
| **api-gateway** | 8080 | Single entry point; validates JWT and routes to services. |

## Architecture

```
                         ┌──────────────┐
                         │   Clients    │
                         └──────┬───────┘
                          JWT   │
                         ┌──────▼───────┐
                         │  api-gateway │
                         └──────┬───────┘
        ┌──────────┬───────────┼────────────┬───────────────┐
        ▼          ▼           ▼            ▼               ▼
   customer   loan-product  loan-management  accounting   notification
   -service    -service      -service        -service      -service
        │                       │                ▲             ▲
        │  CustomerRegistered    │  LoanBooked    │             │
        └────────────────────────┴─ LoanDisbursed ┴─────────────┘
                                    PaymentReceived   (RabbitMQ)
                                    LoanCleared
```

- **Synchronous REST** is used only for reads/validation that need an immediate answer
  (loan-management → customer-service to validate a customer, → loan-product-service for terms).
- **Asynchronous events (RabbitMQ)** carry lifecycle transitions. A single durable topic
  exchange `tezza.events` receives every event (routing key = event name); accounting-service
  and notification-service each bind their own durable queue to the routing keys they care
  about, so one event fans out to both independently.
- **Accounting owns the posting rules.** loan-management publishes business events
  (e.g. *disbursed 5000*); accounting maps the event to a balanced journal.

### Loan lifecycle

Applying for a loan checks the requested principal against the customer's **loan
limit**. There is no manual approval step — eligible applications are disbursed
immediately; ineligible ones are declined and the customer is notified.

```
                 principal ≤ loanLimit        ┌────────────┐
apply ──────────────────────────────────────►│  DISBURSED │→ (REPAYING) → CLEARED
   │                                          └────────────┘
   │             principal > loanLimit        ┌────────────┐
   └─────────────────────────────────────────►│  DECLINED  │  (LoanDeclined → SMS)
                                              └────────────┘
```

Each transition updates loan state, emits an event, and (where money moves) produces a journal.

### Posting rules (accounting-service)

| Event | Journal (Dr / Cr) |
|-------|-------------------|
| LoanDisbursed | Dr Loan Receivable / Cr Cash |
| PaymentReceived | Dr Cash / Cr Loan Receivable (+ Cr Interest Income) |
| FeeCharged | Dr Loan Receivable / Cr Fee Income |
| LoanCleared | close-out / balance check |

## Data ownership (database-per-service)

| Service | Database | Core tables |
|---------|----------|-------------|
| customer | `customer_db` | `customer` |
| loan-product | `product_db` | `loan_product`, `product_fee` |
| accounting | `accounting_db` | `gl_account`, `journal`, `journal_entry`, `posting_rule` |
| loan-management | `loan_db` | `loan`, `repayment_schedule`, `loan_transaction` |
| notification | `notification_db` | `notification_log` |

No service reads another service's tables.

## Tech stack

- Java 21, Spring Boot 3.4, Maven (multi-module)
- PostgreSQL (one container, one DB per service)
- RabbitMQ (event broker — topic exchange + per-service durable queues)
- Flyway (migrations), Lombok
- JWT auth at the gateway

## Running locally

The services are plain Spring Boot apps; the only shared infrastructure (Postgres +
RabbitMQ) runs in Docker. **Start the infrastructure first** — the services connect to
it on startup and won't boot without it.

```bash
cd tezza-loan-application

# 1. Start infrastructure (Postgres on host port 5433 + RabbitMQ on 5673)
docker compose up -d

# 2. Build everything once (installs shared-events into your local Maven repo)
mvn clean install
```

Then run each service in **its own terminal** from the repo root:

```bash
mvn -pl customer-service        spring-boot:run   # :8081
mvn -pl loan-product-service    spring-boot:run   # :8082
mvn -pl accounting-service      spring-boot:run   # :8083
mvn -pl loan-management-service spring-boot:run   # :8084
mvn -pl notification-service    spring-boot:run   # :8085
mvn -pl api-gateway             spring-boot:run   # :8080
```

(Each `spring-boot:run` stays attached to its terminal; Ctrl-C stops it. You can also run
the built jars directly, e.g. `java -jar accounting-service/target/accounting-service-0.0.1-SNAPSHOT.jar`.)

### After a machine restart

The Postgres/RabbitMQ containers don't auto-start, and your data persists in the
`tezza-pgdata` volume, so you only need:

```bash
docker compose up -d        # bring infra back (data is preserved)
# then start the six services again as above
```

Startup order among the six services doesn't matter — loan-management calls
customer/product only per request (not at boot), RabbitMQ queues are durable, and the
gateway routes lazily.

> Postgres is published on host port **5433** and RabbitMQ on **5673** (5432/5672 are
> often already taken locally). The RabbitMQ management UI is at http://localhost:15673
> (user/pass `tezza`/`tezza`).

### End-to-end example (through the gateway)

```bash
GW=http://localhost:8080

# Dev login -> JWT (every /api/** call needs `Authorization: Bearer <token>`)
TOKEN=$(curl -s -X POST $GW/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"teller1"}' | jq -r .token)
A="Authorization: Bearer $TOKEN"

# Register a customer with a loan limit (fires CustomerRegistered -> welcome SMS)
curl -s -X POST $GW/api/customers -H "$A" -H 'Content-Type: application/json' \
  -d '{"fullName":"Carol W","msisdn":"254700555666","nationalId":"NID-0003","loanLimit":20000}'

# Apply against the seeded product #1. principal (12000) <= loanLimit (20000)
# => the loan is disbursed immediately (status DISBURSED), journal + SMS fire.
curl -s -X POST $GW/api/loans -H "$A" -H 'Content-Type: application/json' \
  -d '{"customerId":1,"productId":1,"principal":12000}'
curl -s -X POST $GW/api/loans/1/payments -H "$A" -H 'Content-Type: application/json' -d '{"amount":5000}'
curl -s -X POST $GW/api/loans/1/payments -H "$A" -H 'Content-Type: application/json' -d '{"amount":9160}'  # clears

# An application above the limit is DECLINED (no money moves; not-eligible SMS sent):
#   curl -s -X POST $GW/api/loans -H "$A" -H 'Content-Type: application/json' \
#     -d '{"customerId":1,"productId":1,"principal":999999}'

# Inspect the ledger the events produced
curl -s $GW/api/gl-accounts -H "$A"
curl -s $GW/api/journals    -H "$A"
```

## Module layout

```
tezza-loan-application/
├── pom.xml                  # parent aggregator
├── docker-compose.yml       # postgres, rabbitmq
├── shared-events/           # event contracts shared by all services
├── customer-service/
├── loan-product-service/
├── accounting-service/
├── loan-management-service/
├── notification-service/
└── api-gateway/
```

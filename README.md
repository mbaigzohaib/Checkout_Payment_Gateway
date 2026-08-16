# Payment Gateway

E-commerce merchants need a simple way to collect payment from shoppers online.
Processing a card payment involves several parties — the shopper, the merchant, a
payment gateway, and an acquiring bank that actually authorizes the transaction against
the shopper's card.

This project implements the **payment gateway**: an API that lets a merchant submit a
card payment on behalf of a shopper, forward it to an acquiring bank for authorization,
and retrieve the details of a payment later for reconciliation and reporting. The
acquiring bank itself is simulated (provided by Checkout.com) so the full flow can be
tested without a real banking connection.

```
Shopper ↔ Merchant ↔ Payment Gateway (this project) ↔ Acquiring Bank (simulated)
```

Design rationale, assumptions, and diagrams: see [`DESIGN.md`](./DESIGN.md).

## Stack

- Java 17
- Spring Boot 3.1.5
- Gradle (build tool)
- Jakarta Bean Validation (request field validation)
- springdoc-openapi / Swagger UI (API documentation)
- Spring Boot Actuator (health endpoint)

## Prerequisites

- JDK 17
- Docker (to run the acquiring bank simulator)

## Setup & running

**1. Start the acquiring bank simulator**
```
docker-compose up -d
```

**2. Run the application**
```
./gradlew bootRun
```
App runs on `localhost:8090`.

**3. Health check**
```
curl http://localhost:8090/actuator/health
```
Expected response:
```json
{
  "status": "UP"
}
```

## API documentation

Interactive Swagger UI: [http://localhost:8090/swagger-ui/index.html](http://localhost:8090/swagger-ui/index.html)
(app must be running locally first)

**`POST /v1/payments`**
```
curl -X POST http://localhost:8090/v1/payments \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "2222405343248877",
    "expiry_month": 4,
    "expiry_year": 2030,
    "currency": "GBP",
    "amount": 100,
    "cvv": "123"
  }'
```
Returns `201` (`Authorized`/`Declined`), `400` (`Rejected` - invalid input, no bank
call made), or `503` (acquiring bank unreachable).

**`GET /v1/payments/{id}`**
```
curl http://localhost:8090/v1/payments/{id}
```
Returns `200`, or `404` if not found.

## Tests

```
./gradlew test
```
Unit tests, mocked HTTP integration tests, and end-to-end tests against the real
bank simulator (auto-skipped if Docker isn't running).

## Architecture

**Request flow** — how a payment moves from the merchant through validation, the
bank simulator, and out to one of the four possible outcomes:

![Sequence flow](diagrams/sequence-flow.svg)

**Components** — how the codebase is layered internally, from the controller down
to the shared request/response models:

![Component diagram](diagrams/component-diagram.svg)

Full breakdown in [`DESIGN.md`](./DESIGN.md).

## Notes

- CVV is never persisted or returned.
- Only the last four digits of the card number are ever persisted or returned.# Checkout_Payment_Gateway

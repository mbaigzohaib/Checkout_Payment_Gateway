# Payment Gateway — Design & Assumptions

## 1. Overview

This service exposes two endpoints for a merchant to process and retrieve card payments,
forwarding valid requests to a simulated acquiring bank and never exposing full card
numbers or CVV.

```
Shopper -> Merchant -> Payment Gateway (this service) -> Acquiring Bank (simulator)
```

## 2. Endpoints

### 2.1 `POST /v1/payments`

Processes a new card payment.

**Request body**

| Field | Type | Rules |
|---|---|---|
| card_number | string | required, 14–19 chars, numeric only |
| expiry_month | int | required, 1–12 |
| expiry_year | int | required, month+year combination must be in the future |
| currency | string | required, exactly 3 chars, one of a fixed 3-code allow-list (see §5.2) |
| amount | int | required, integer, minor currency unit |
| cvv | string | required, 3–4 chars, numeric only |

**Response — 201 Created** (status `Authorized` or `Declined`)

| Field | Notes |
|---|---|
| id | GUID |
| status | `Authorized` \| `Declined` |
| card_number_last_four | last 4 digits only — never the full PAN |
| expiry_month / expiry_year | echoed from request |
| currency | echoed from request |
| amount | echoed from request |

**Response — 4xx** (status `Rejected`)
Returned when the gateway's own validation fails, before any call to the bank.
Body contains a `status: Rejected` plus a list of validation error reasons. No bank
interaction occurred, so no bank-derived fields exist.

**CVV is never included in any response**, and is not persisted (see §5.4).

### 2.2 `GET /v1/payments/{id}`

Retrieves a previously processed payment by id.

- **200 OK** — same shape as the `POST` success response above.
- **404 Not Found** — id does not exist.

## 3. Processing flow (POST /v1/payments)

1. Validate the request against the field rules in §2.1.
2. If invalid → build a `Rejected` result, return immediately. **No bank call, no
   persistence of a bank-derived record.**
3. If valid → map the request into the bank simulator's contract (see §4) and call it.
4. Interpret the bank's response:
  - `authorized: true` → `Authorized`
  - `authorized: false` → `Declined`
  - HTTP `503` from the bank → treated as a distinct failure path (see §5.3) — **not**
    silently mapped to `Declined`.
5. Persist the result (Authorized/Declined) via the in-memory repository.
6. Return the response to the merchant.

## 4. Bank simulator contract (external dependency)

- `POST http://localhost:8080/payments`
- Request: `{ card_number, expiry_date: "MM/YYYY", currency, amount, cvv }`
  — note the gateway must **combine** its separate `expiry_month`/`expiry_year` fields
  into this single zero-padded string before calling the bank.
- Response: `{ authorized: boolean, authorization_code?: string }` on success (`200`),
  or `503` if the bank itself is unavailable (simulated via card numbers ending in `0`).

## 5. Key design decisions & assumptions

These are explicitly called out per the exercise's request to document assumptions made.

### 5.1 Rejected vs Declined
`Rejected` = the gateway itself refused the request (bad input) without ever contacting
the bank. `Declined` = the bank was contacted and said no. This distinction is
preserved end-to-end and is core to the design, not just a status label.

### 5.2 Currency allow-list
The requirements cap validation at "no more than 3 currency codes" without naming them.
**Assumption:** the service supports `USD`, `GBP`, `EUR` — a small fixed allow-list
rather than pulling in a full ISO-4217 library, matching the "don't over-engineer"
guidance.

### 5.3 Bank returns `503 Service Unavailable`
This scenario doesn't map cleanly onto the original three outcomes (Authorized /
Declined / Rejected), since the request was valid and *was* sent to the bank, but no
authorization decision was ever made.
**Assumption:** this is treated as a distinct gateway-level failure — the gateway
returns a `5xx` to the merchant and does **not** persist a payment record, since no
authorization outcome exists to store. This is flagged as a genuine ambiguity in the
spec rather than a confident interpretation.

### 5.4 CVV handling
CVV is required in the request (needed to call the bank) but is **never persisted and
never returned** in any response, in line with standard PCI-style handling of
sensitive authentication data. It exists only transiently in memory during request
processing.

### 5.5 Full card number handling
Only the last four digits are ever persisted or returned. **Assumption:** the full
card number does not need to be persisted at all for this exercise, since no
requirement calls for it to be retrieved later, and *not* storing it removes an entire
class of compliance risk by design.

### 5.6 Payment id format
A random GUID/UUID, per the explicit suggestion in the requirements doc.

### 5.7 Storage
Uses the provided in-memory `PaymentsRepository` test double, per the exercise note
that no real database is required.

### 5.8 API versioning and resource naming
Both endpoints are versioned and consistently pluralized: `POST /v1/payments` and
`GET /v1/payments/{id}` (the original skeleton had an inconsistency here — `POST
/payments` vs `GET /payment/{id}` — fixed as part of this work). URI versioning
(`/v1/...`) was chosen over header-based versioning for visibility and simplicity,
appropriate given this is a two-endpoint service; a header-based scheme would be
worth reconsidering if the API surface grew significantly.

### 5.9 Packaging/Hosting
No Dockerfile was built for the gateway service itself (the provided `docker-compose.yml`
for the bank simulator is unrelated and was not touched). This wasn't called for by the
functional requirements — it stems from "Packaging/Hosting" being listed separately as
an interview competency. Given the exercise's explicit guidance against over-engineering,
this is addressed verbally in the review rather than as a built artifact: the intended
approach would be a multi-stage Docker build (JDK build stage → slim JRE runtime stage,
non-root user, dependency layer caching), consistent with how the bank simulator itself
is already containerized.

### 5.10 API security
No authentication, authorization, or rate limiting is implemented on these endpoints.
This is a deliberate scope decision, not an oversight: a merchant-facing payments API
would realistically need API key or OAuth2 client-credential authentication, TLS
termination (typically handled at a load balancer, not application code), and rate
limiting (typically an API gateway concern) — but adding these would meaningfully
expand the codebase (auth middleware, credential storage, associated tests) beyond
what the two stated functional requirements call for, in tension with the exercise's
explicit guidance against over-engineering. Noted here as a known gap and a natural
next step, consistent with the scope boundary below.

### 5.11 Scope boundary
Per the "don't over-engineer" guidance, the following are intentionally **out of
scope** for this exercise, but noted here as natural next steps: idempotency keys for
retrying payments, authentication/authorization on the merchant-facing API, rate
limiting, refunds/captures/voids, and multi-bank routing.
# RATIONALE.md

Design, tests and limits for the book-a-cabin feature. The API itself is in [DESIGN.md](DESIGN.md).

## 1. Retry safety

The client chooses a UUID and sends `PUT /api/reservations/{id}`, reusing the id on every retry. The service looks the id up before doing anything else. Lookup, overlap check and save happen under one lock, so two simultaneous requests cannot both pass the checks.

- An `Idempotency-Key` header on `POST` would need a key store and an expiry rule. Here the reservation's own id is the key.
- A natural key (cabin and dates) would answer a successful booking's retry with `409`.

Cost: the client must keep the id until it gets an answer. The lock serialises all bookings, which is acceptable for one small lodge on one instance. It does not work across several instances.

## 2. Status codes

| Code | Why |
|---|---|
| `201` + `Location` | This request created the reservation |
| `200` | The same request was already processed. Nothing new happened, and it is not an error |
| `409` | The request is well formed but clashes with what is stored: dates taken, or an id reused for different terms |
| `404` | The cabin or reservation does not exist |
| `400` | The client must change the request: bad fields, bad dates, too many guests. No `422`, to stay consistent with the existing handler |
| `204` | Cancelled. A repeat gets the same answer |

A retry after cancellation returns `200` with `status: CANCELLED`. The original request was processed, so it must not book again.

## 3. Existing endpoints

`/api/bookings` and `/api/cabins` are unchanged, and their 14 tests pass unmodified. The only shared edit is one added `409` handler. The new feature has its own resource and store, because adding status and history to `Booking` would have changed what the front desk sees.

Cost: there are two stores. New reservations check both. Front-desk bookings do not check reservations, so the front desk can still double-book. To close this, move the front desk to `/api/reservations`, then retire the old write endpoints.

## 4. History

A cancellation appends an event and deletes nothing. Each event keeps the terms and total price of that moment. History is held in memory, like the rest of the starter, so it does not survive a restart. A database is needed before the lodge can rely on it in a dispute.

## 5. Seasonal pricing without a rewrite

`PricingPolicy.totalFor(cabin, dates)` already receives the dates, so date-based rates fit without changing its signature. Seasonal pricing replaces `FlatRatePricing`. The URIs, request body and status codes stay the same, and existing reservations keep the price stored when they were booked.

## 6. Improvement: availability

`GET /api/cabins/{id}/availability?from=&to=` tells a guest whether a cabin is free, what the stay costs and which dates are taken, before they try to book. On a poor connection this avoids round trips that end in `409`. It reads both stores, so front-desk bookings show up too. It is advisory: someone else can still book first.

## 7. Tests

`mvn clean test`: 112 tests, 0 failures. The 14 starter tests are unmodified.

Covered:

- **Retry safety:** the same `PUT` twice gives `201` then `200`, with one reservation and one event. A reused id with a different body gives `409`. A retry after cancel does not revive the stay.
- **Concurrency:** 50 rounds of 8 threads, for simultaneous retries and for different ids on the same dates. One winner each round. A repository test also saves the same id from 8 threads and asserts one entry.
- **Errors:** `400`, `404` and `409` paths, with messages asserted on the main cases, including null guards for `cabinId` and dates. The global handler's `invalid` and `notFound` paths are unit tested directly.
- **Overlap edges:** same-day turnover and one-night overlaps, against reservations and front-desk bookings.
- **Past check-in:** rejected with `400` ("Check-in cannot be in the past").
- **Front-desk gap, characterised:** a sequential test shows `POST /api/bookings` still creates a booking that overlaps an existing reservation. This matches the design documented in §3.
- **Cancel, history, availability, pricing, model rules.**

Do the concurrency tests detect a missing lock? I removed `synchronized` from `ReservationService.reserve` and ran `ReservationRetryTest`. 2 of 5 tests failed, both in the first round:

| Test | Expected created | Actual |
|---|---|---|
| Same id sent at once | 1 | 2 |
| Different ids, same dates | 1 | 8 |

The lock was then restored. This was one run, and it checks one fault only.

Not covered:

- No coverage or mutation tool (JaCoCo, PIT), so no percentage is claimed.
- No load test, and no test across several application instances.
- Persistence: data is lost on restart.
- The exported `openapi.yaml` has no automated test against behaviour.
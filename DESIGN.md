# DESIGN.md: Book-a-Cabin, Kakum Lodge

New resource `/api/reservations`. The [existing `/api/bookings` endpoints](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/controller/BookingController.java#L15-L47) are unchanged.

## Resource model

Reservation: `id` (UUID chosen by the client), `cabinId`, `checkIn`, `checkOut`, `guests`, `guestName`, `phone`, `nights`, `totalPrice`, `status` (`CONFIRMED` or `CANCELLED`). The server computes the price; the client never sends it. Request validation mirrors the [booking request](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/dto/BookingRequest.java#L9-L15).

## URIs, verbs, status codes

| Operation | Request | Success | Errors |
|---|---|---|---|
| Book a cabin | `PUT /api/reservations/{id}` | `201` + `Location` first time; `200` on identical repeat | `400` invalid input, check-out not after check-in, check-in in the past, stay over 365 nights, guests above [`sleeps`](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/model/Cabin.java#L8-L9) · `404` unknown cabin · `409` overlapping dates, or id reused with a different body |
| Read | `GET /api/reservations/{id}` | `200` | `404` · `400` id not a UUID |
| List | `GET /api/reservations?cabinId=` | `200` (new reservations only) | `400` non-numeric `cabinId` |
| Cancel | `DELETE /api/reservations/{id}` | `204` (also on repeat); record kept as `CANCELLED` | `404` · `400` id not a UUID |
| History | `GET /api/reservations/{id}/history` | `200` | `404` · `400` id not a UUID |
| Availability (improvement) | `GET /api/cabins/{id}/availability?from=&to=` | `200` | `404` · `400` |

Overlap rule: `[checkIn, checkOut)`, so same-day turnover is allowed. It is checked against active reservations and [existing bookings](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/repository/BookingRepository.java#L29-L31) for the cabin.

## When the same request arrives twice

| Request | State after | Status |
|---|---|---|
| 1st `PUT /{id}` | one reservation, one `CREATED` event | `201` + `Location` |
| 2nd `PUT /{id}`, same body | unchanged, no new event | `200`, same body |
| `PUT /{id}`, different body | unchanged | `409` |
| `PUT /{new-id}`, overlapping dates | unchanged | `409` |
| `DELETE /{id}` twice | one `CANCELLED` event | `204`, `204` |
| `PUT /{id}`, same body, after cancel | stays `CANCELLED`, no new event | `200` |

<br />
<br />

```mermaid
sequenceDiagram
    participant App as Guest app
    participant C as Controller
    participant S as Service
    participant R as Repositories

    App->>C: PUT /api/reservations/{id} (body)
    C->>C: @Valid checks the body
    C->>S: reserve(id, request)
    Note over S: take lock
    S->>R: find reservation by id
    R-->>S: none
    S->>R: check cabin, capacity and dates
    S->>R: save reservation with CREATED event
    Note over S: release lock
    S-->>C: outcome: created = true
    C--xApp: 201 + Location (response lost)

    Note over App: times out, retries with the same id and body

    App->>C: PUT /api/reservations/{id} (same body)
    C->>C: @Valid checks the body
    C->>S: reserve(id, request)
    Note over S: take lock
    S->>R: find reservation by id
    R-->>S: found
    Note over S: same terms, nothing to save
    Note over S: release lock
    S-->>C: outcome: created = false
    C-->>App: 200 + same body
```

## Why this retry-safety mechanism

The guest app generates a UUID once per booking and reuses it on retries. `PUT` is idempotent by definition, and the id stored on the record is the key, so there is no key store and no expiry to manage.

| Option | Verdict |
|---|---|
| Natural key (cabin + dates) alone | Rejected: a retry gets `409` for a booking that succeeded |
| `Idempotency-Key` header on `POST` | Rejected: needs a key store, expiry and key-reuse handling |
| Client UUID + `PUT` | Chosen |

Cost: clients must generate good ids and reuse them on retry. A retry never revives a cancelled stay; rebooking needs a new id.

Two retries can arrive together, so the service finds the id, checks overlap and saves under one lock. Reads need no lock: reservations are immutable, and a change replaces the whole object atomically. With a database this becomes a primary key on `id` plus a transaction.

## Layers

| Layer | Owns |
|---|---|
| `ReservationController`, `AvailabilityController` | Path, `@Valid`, `201` vs `200`, `Location`. No rules |
| `ReservationService` | Retry check, capacity rule, conflict check, pricing call, cancel, history, lock. No HTTP |
| `AvailabilityService` | Read-only availability and quote |
| `StayCalendar` | Is a date range taken, and which ranges are occupied, across reservations and bookings |
| `PricingPolicy` / `FlatRatePricing` | Total price for a cabin and dates |
| `ReservationRepository` | In-memory storage only |
| Model: `Reservation`, `StayTerms`, `DateRange`, `ReservationEvent` | Immutable values. `StayTerms` refuses an invalid stay; `DateRange` holds the one overlap rule |

Constructor injection throughout, as in the [starter](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/service/BookingService.java#L20-L23). DTOs at the boundary; entities never leave the controller. A `Clock` is injected so event times are testable.

Errors: `ConflictException` has two subclasses, `IdReusedException` and `CabinUnavailableException`. The existing [`GlobalExceptionHandler`](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/web/GlobalExceptionHandler.java#L16-L41) maps both to `409` with the existing [error shape](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/web/GlobalExceptionHandler.java#L18). The two are told apart by their message.

## History

Each reservation has an append-only event list (`CREATED`, `CANCELLED`) with a snapshot of the terms and price at that moment. Repeats add no events, and reservations are never deleted (a booking [`DELETE`](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/service/BookingService.java#L47-L50) erases the row), so a disputed stay can be reconstructed.

## Seasonal pricing later

The price comes from a `PricingPolicy` and is stored at booking time. Seasonal pricing replaces that one implementation: the class is replaced, not added next to it, because two `PricingPolicy` beans would make startup ambiguous. URIs, verbs, request body and status codes stay the same, and old reservations keep their price.

## Improvement beyond the brief

The availability endpoint lets the guest app show free cabins and a price before booking, so fewer `409`s over a poor connection. It also returns the cabin's upcoming occupied date ranges (those ending after `from`) from both stores, reservations and old bookings, so there is one answer to "when is this cabin taken?". It is read-only and advisory: a `409` is still possible if someone books in between.

## Known gap

Front-desk `POST` and `PUT` on `/api/bookings` skip the overlap check ([create](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/service/BookingService.java#L32-L37), [update](https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1/blob/59c4892/src/main/java/com/kakum/lodge/service/BookingService.java#L39-L45)). They are left unchanged because the front desk relies on them.
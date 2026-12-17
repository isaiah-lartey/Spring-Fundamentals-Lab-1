# Kakum Lodge: Cabins API

A REST API for Kakum Lodge, which rents out cabins. The front desk uses it to manage cabins and bookings. Guest apps use it to book a cabin safely, even over an unreliable connection.

- [What you need](#what-you-need)
- [Run it](#run-it)
- [Try it](#try-it)
- [Endpoints](#endpoints)
- [Rules worth knowing](#rules-worth-knowing)
- [How the code is organised](#how-the-code-is-organised)
- [Run the tests](#run-the-tests)
- [Contribute](#contribute)
- [Known limitations](#known-limitations)
- [More documents](#more-documents)

## What you need

| Tool | Version | Check with |
|---|---|---|
| Git | any recent | `git --version` |
| Java (JDK) | 21 or newer | `java -version` |
| Maven | 3.6.3 or newer | `mvn -version` |

No database or other service is needed. The first build downloads dependencies, so it needs an internet connection.

The project uses Spring Boot 4.1.2 and springdoc 3.1.1.

## Run it

```bash
git clone https://github.com/isaiah-lartey/Spring-Fundamentals-Lab-1.git
cd Spring-Fundamentals-Lab-1
mvn spring-boot:run
```

The API is ready when the log says `Started LodgeApiApplication`. Stop it with `Ctrl+C`.

| Address | What is there |
|---|---|
| http://localhost:8080/swagger-ui.html | Interactive docs: try every endpoint in the browser |
| http://localhost:8080/v3/api-docs.yaml | The OpenAPI description |

If port 8080 is taken, change `server.port` in `src/main/resources/application.properties`.

**Data is held in memory.** Every restart goes back to this starting data:

| Cabin id | Name | Sleeps | Nightly rate |
|---|---|---|---|
| 1 | Canopy | 2 | 650.00 |
| 2 | Riverside | 4 | 900.00 |
| 3 | Forest Family | 6 | 1200.00 |

There are also two front-desk bookings: cabin 2 from 2026-12-20 to 2026-12-23, and cabin 1 from 2026-12-27 to 2026-12-29.

## Try it

Run these in a second terminal while the app is running. They are written for Bash (on Windows, use Git Bash).

**1. List the cabins**

```bash
curl http://localhost:8080/api/cabins
```

**2. Check that a cabin is free**

```bash
curl "http://localhost:8080/api/cabins/3/availability?from=2027-01-08&to=2027-01-11"
```

**3. Book it**

You choose the reservation id, which must be a UUID. Make a new one for each new booking.

```bash
curl -i -X PUT http://localhost:8080/api/reservations/11111111-1111-1111-1111-111111111111 \
  -H "Content-Type: application/json" \
  -d '{"cabinId":3,"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,"guestName":"Nana Asante","phone":"0277001122"}'
```

The answer is `201 Created`.

**4. Send the same command again**

The answer is `200 OK` with the same reservation. No second booking is made. This is what an app should do when a request times out: send the same id and body again.

**5. Try to book the same dates under another id**

Run the command from step 3 with a different id, such as `22222222-2222-2222-2222-222222222222`. The answer is `409 Conflict`.

**6. Cancel, then read the history**

```bash
curl -i -X DELETE http://localhost:8080/api/reservations/11111111-1111-1111-1111-111111111111
curl http://localhost:8080/api/reservations/11111111-1111-1111-1111-111111111111/history
```

## Endpoints

### Reservations (retry-safe booking)

| Method | Path | What it does |
|---|---|---|
| PUT | `/api/reservations/{id}` | Book a cabin |
| GET | `/api/reservations` | List reservations (optional `?cabinId=`) |
| GET | `/api/reservations/{id}` | Fetch one reservation |
| DELETE | `/api/reservations/{id}` | Cancel. The record is kept |
| GET | `/api/reservations/{id}/history` | Every change, oldest first |
| GET | `/api/cabins/{id}/availability?from=&to=` | Is the cabin free, what would it cost, and which dates are taken |

### Cabins and front-desk bookings

| Method | Path | What it does |
|---|---|---|
| GET | `/api/cabins` | List the cabins |
| GET | `/api/cabins/{id}` | Fetch one cabin |
| POST | `/api/cabins` | Add a cabin |
| PUT | `/api/cabins/{id}` | Change a cabin |
| DELETE | `/api/cabins/{id}` | Remove a cabin |
| GET | `/api/bookings` | List bookings (optional `?cabinId=`) |
| GET | `/api/bookings/{id}` | Fetch one booking |
| POST | `/api/bookings` | Make a booking |
| PUT | `/api/bookings/{id}` | Change a booking |
| DELETE | `/api/bookings/{id}` | Delete a booking |

The front desk depends on these. Do not change how they behave without agreeing it first.

A **booking** (`/api/bookings`) and a **reservation** (`/api/reservations`) are stored separately. Only reservations are retry-safe, check for overlaps and keep history.

## Rules worth knowing

- Dates are `yyyy-MM-dd`. `checkOut` is the day the guest leaves, so another stay can start that day.
- `guests` must be at least 1 and no more than the cabin sleeps.
- A reservation cannot be longer than 365 nights.
- The server calculates the price. Clients never send it.
- Reusing a reservation id with different details is refused.
- Retrying a cancelled reservation returns it as `CANCELLED`. To book again, use a new id.

### Status codes for reservations

| Code | Meaning |
|---|---|
| `200` | Success. For `PUT`, this request was already processed |
| `201` | A new reservation was created |
| `204` | Cancelled |
| `400` | The request is invalid |
| `404` | No such cabin or reservation |
| `409` | The dates are taken, or the id was used for different details |

Most errors look like this. `fields` lists each invalid field:

```json
{
  "timestamp": "2026-12-17T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid request",
  "fields": { "guestName": "must not be blank" }
}
```

Broken JSON, a badly formed id or date, and a missing query parameter also return this error shape with status 400.

## How the code is organised

A request passes through three layers:

```
controller  ->  service  ->  repository
(HTTP)          (rules)      (storage)
```

Everything is under `src/main/java/com/kakum/lodge/`:

| Folder | Contents |
|---|---|
| `controller` | URLs, input validation, status codes |
| `service` | Business rules: retries, overlaps, capacity, cancelling |
| `repository` | In-memory storage |
| `model` | The things the business works with, such as `Reservation` |
| `dto` | Request and response shapes. Controllers never return model objects |
| `pricing` | How a stay is priced |
| `exception`, `web` | Errors and how they become responses |
| `config` | Application setup, such as the clock |

To follow a booking, start at `ReservationController.reserve`, then read `ReservationService.reserve`.

## Run the tests

```bash
mvn clean test
```

A good run ends with `BUILD SUCCESS`. To run one test class:

```bash
mvn test -Dtest=ReservationRetryTest
```

112 tests, 0 failures. They cover retry safety, overlap edges, every error path, concurrency, cancel and history. What is not covered: coverage or mutation tooling, load tests, multiple instances, persistence, and testing the exported [openapi.yaml](openapi.yaml). Full detail in [RATIONALE.md](RATIONALE.md).


## Known limitations

- **Front-desk bookings can double-book.** `/api/bookings` does not check for overlaps with other bookings or with reservations. Reservations do check both.
- **Data is lost on restart,** including history.
- **Run one instance only.** The lock that prevents double reservations does not work across several instances.
- **There is no login.** Anyone who can reach the API can use it.
- **Guest phone numbers are returned to any caller**. There is no auth yet; masking or restricting `phone` belongs with the auth work.
- `findByCabinId` scans the whole in-memory map. Fine at this size. A real database would index on `cabin_id` and `(cabin_id, check_in, check_out)`.

## More documents

- [DESIGN.md](DESIGN.md) — resource model, URIs, verbs, status codes, and retry behaviour
- [RATIONALE.md](RATIONALE.md) — design reasoning, test note and known limits
- [AI_USE.md](AI_USE.md) — how AI tools were used, what was verified, what was rejected
- [openapi.yaml](openapi.yaml) — the OpenAPI description generated from the running app
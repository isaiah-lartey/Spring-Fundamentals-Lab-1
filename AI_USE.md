# AI_USE.md

## 1. Tools
- **DeepSeek**, December 2026.
- **Claude**, December 2026.

## 2. What each was used for
**DeepSeek:** summarised the SE06 materials, linked them to the lab, broke the lab into chapter-mapped subproblems, and ran a per-chapter simulation before any code was written. It then drafted the design, the production code, the tests, the OpenAPI annotations and the Mermaid diagram.

**Claude:** broke the lab into commit-based divisions and worked through them commit by commit with me. It reviewed the drafted code and produced the corrected retry sequence diagram.

**I** (the user): reviewed every file before committing, checked that the code was not over-engineered, asked for options and trade-offs on each decision so I could choose what fit the scenario, decided the retry mechanism (client-UUID `PUT`), decided to leave `/api/bookings` untouched, chose the event-log model, ran every build, made every commit, and ran `ReservationRetryTest` with the lock removed.

## 3. What I verified, and how
- Ran `mvn test` or `mvn clean test` as commits were added. Last full run: 112 tests, 0 failures.
- Removed `synchronized` from `ReservationService.reserve` and ran `ReservationRetryTest`: 2 of 5 failed. Restored it.
- Read the starter's `BookingService`, `BookingRepository`, `GlobalExceptionHandler` and `BookingApiTest` before the first commit, to confirm the design's claims about seed data, `ApiError` shape, and the endpoints that must not change.

## 4. What I rejected or corrected
- **Idempotency-Key on `POST`** (DeepSeek's first design): needs a key store and TTL, and the IETF draft is not a finished standard. Replaced with client-UUID `PUT /api/reservations/{id}`.
- **Reusing the `Booking` model** (DeepSeek): no status, price or history; front-desk `PUT` would overwrite fields. Replaced with a separate `Reservation` model; overlap check reads both stores.
- **`withStatus`** (DeepSeek): replacing the `Reservation` on cancel discards prior state, breaking "disputed stay reconstructed". Replaced with an append-only event log.
- **`@Transactional`** (Claude): the repository is a `ConcurrentHashMap`, not a database. Removed.
- **Retry sequence diagram** (DeepSeek's first version): missing service return arrows, lock on the wrong layer. Redrawn.
- **`int nights`** (DeepSeek): overflow-prone cast. Became `long nights()` plus a 365-night cap.
- **Design** (Claude): cut down to what the brief asks for.
- **Review findings (past check-in, null guards, malformed input, handler and repository tests):** fixed in the `fix/review-cleanup` branch. The one item I did not change was the claim that `reserve` was not atomic; it already runs find, check and save under one lock, and the code now says so in a comment.

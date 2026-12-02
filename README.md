# Ticketing API

REST API for event ticketing, built with Spring Boot, MySQL and Flyway. Organizers publish events, users book tickets, and the system guarantees an event is never oversold, even under concurrent requests.

## Features

- Event management (create, read, update, delete) with request validation
- User registration and login with BCrypt-hashed passwords
- Stateless JWT authentication with role-based access (`USER`, `ORGANIZER`, `ADMIN`)
- Ticket booking with capacity checks, cancellation, and per-user booking history
- Concurrency-safe booking using a pessimistic row lock (see below)
- Versioned database schema with Flyway migrations
- Consistent JSON error responses (RFC 9457 problem details)

## Tech stack

Java 21, Spring Boot 4, Spring Web, Spring Data JPA (Hibernate), Spring Security (OAuth2 resource server with Nimbus JWT), MySQL 8, Flyway, Lombok, Maven

## Running locally

**Prerequisites:** Java 21, MySQL 8 running locally.

1. Create the database:
   ```sql
   CREATE DATABASE ticketing;
   ```
2. Set environment variables (never commit these):
   ```powershell
   setx DB_PASSWORD "your_mysql_password"
   setx JWT_SECRET "a_random_secret_of_at_least_32_characters"
   ```
   Restart your terminal or IDE afterwards so they are picked up.
3. Start the app (Flyway creates the schema on first run):
   ```powershell
   .\mvnw spring-boot:run
   ```
   The API is available at `http://localhost:8080`.

## API overview

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Create an account (always role `USER`) |
| POST | `/api/auth/login` | Public | Returns a JWT access token |
| GET | `/api/events`, `/api/events/{id}` | Public | List or view events |
| POST | `/api/events` | Organizer, Admin | Create an event |
| PUT | `/api/events/{id}` | Organizer, Admin | Update an event |
| DELETE | `/api/events/{id}` | Admin | Delete an event (409 if it has bookings) |
| POST | `/api/bookings` | Authenticated | Book tickets (1 to 10 per request) |
| GET | `/api/bookings` | Authenticated | List your bookings |
| GET | `/api/bookings/{id}` | Authenticated | View one of your bookings |
| DELETE | `/api/bookings/{id}` | Authenticated | Cancel one of your bookings (soft delete) |

Send the token as `Authorization: Bearer <token>`. Tokens expire after 60 minutes.

New accounts are always `USER`, so nobody can register as an admin. To promote an account during development:

```sql
UPDATE users SET role = 'ORGANIZER' WHERE email = 'you@example.com';
```

Log in again afterwards: the role is stored inside the token when it is issued.

## Concurrency: preventing overbooking

**Problem.** The first version of booking checked remaining capacity and then inserted a row. Under concurrent requests, several transactions read the same "tickets sold" value before any of them committed, so all of them passed the check.

**Reproduction.** `scripts/race_test.py` creates a 1-seat event and fires 100 booking requests from 50 threads, then reports how many tickets were sold.

```powershell
$env:RACE_EMAIL = "admin@example.com"
$env:RACE_PASSWORD = "your_password"
python scripts\race_test.py
```

| | Successful bookings | Tickets sold (capacity 1) | Result |
|---|---|---|---|
| Without locking | 10 | 10 | Overbooked |
| With row lock | 1 | 1 | OK (repeated runs) |

**Fix.** `BookingService.create` loads the event with a pessimistic write lock (`SELECT ... FOR UPDATE`) as its first query, then checks capacity and inserts. Concurrent requests for the same event queue behind the lock, so each one sees every booking committed before it.

The lock has to come first. Under MySQL's default REPEATABLE READ isolation, an earlier plain read would pin a stale snapshot and hide other bookings from the capacity query.

**Trade-off.** Bookings for the same event are serialized, while different events still book in parallel. Optimistic locking (a version column with retries) avoids waiting and suits low contention, but a ticket on-sale concentrates requests on one row, where most retries would fail.

## Design decisions

- **Remaining capacity is calculated, not stored.** It is the event capacity minus the sum of confirmed bookings, so there is no counter to drift out of sync, and cancelling frees tickets automatically.
- **Cancelling is a soft delete.** `DELETE /api/bookings/{id}` sets the status to `CANCELLED` and keeps the row, preserving history for disputes and reporting.
- **Ownership checks return 404, not 403.** Requesting or cancelling someone else's booking looks the same as a missing one, so ids cannot be probed (protection against insecure direct object references).
- **Login errors are identical for unknown email and wrong password**, so the endpoint cannot be used to discover registered emails.
- **DTOs everywhere.** Entities are never returned from controllers, so internal fields such as password hashes cannot leak and the API can evolve independently of the schema.
- **Flyway owns the schema.** Hibernate runs with `ddl-auto: validate` and only checks that entities match the database. Applied migrations are never edited. `V4` exists because a typo in a `CHECK` constraint in `V3` was fixed with a new migration, as it would be in production.
- **Secrets come from environment variables** (`DB_PASSWORD`, `JWT_SECRET`) and are never committed.

## Project structure

```
src/main/java/com/motupa/ticketing
  config/        security and JWT configuration
  controller/    REST controllers
  service/       business logic and transactions
  repository/    Spring Data JPA repositories
  entity/        JPA entities and enums
  request/       incoming DTOs with validation
  response/      outgoing DTOs
  exception/     custom exceptions and global handler
src/main/resources/db/migration   Flyway migrations (V1 to V4)
scripts/                          concurrency test script
```

## Roadmap

- [x] Event CRUD with validation and error handling
- [x] Registration, JWT login and role-based access
- [x] Bookings with concurrency-safe capacity checks
- [ ] Unit tests (Mockito) for booking rules
- [ ] Integration tests with Testcontainers, including the race test as a JUnit test
- [ ] GitHub Actions CI
- [ ] Dockerfile and docker-compose
- [ ] OpenAPI/Swagger documentation
- [ ] Deployment

## Author

Survive Motupa ([@motupams](https://github.com/motupams))
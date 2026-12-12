# Hospital Booking API

![CI](https://github.com/Vhariscmh/hospital-booking/actions/workflows/ci.yml/badge.svg)

A REST API for finding doctors and booking appointments. Patients register, search doctors, view free time slots and book; doctors publish their availability and complete appointments; admins create doctor accounts.

The main design point is **double-booking prevention**: two patients cannot book the same slot, even when their requests arrive at the same moment.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8-blue)

**Live demo:** [Swagger UI on Railway](https://hospital-booking-production-2497b454.up.railway.app/swagger-ui.html)
(hosted on a Railway trial plan, so it may be offline when the trial ends)

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5, Spring Web |
| Security | Spring Security, JWT (stateless), BCrypt password hashing |
| Persistence | Spring Data JPA (Hibernate), MySQL 8 |
| Testing | JUnit 5, Mockito, Spring Boot Test (separate MySQL test database) |
| API testing | Robot Framework |
| Coverage | JaCoCo |
| CI | GitHub Actions (JUnit + Robot) |
| Build | Maven |
| Deployment | Docker, Railway |

## Features

| Role | Can do |
|---|---|
| Patient | Register, log in, search doctors, view free slots, book, cancel and list own appointments |
| Doctor | Log in, publish future slots, list own appointments, mark an appointment as completed |
| Admin | Create doctor accounts |

Validation rules:

- Slots must be in the future, and the end time must be after the start time.
- Overlapping slots and oversized time windows are rejected.
- Only the patient who booked can cancel, and only a `BOOKED` appointment can be cancelled or completed.
- Only the doctor who owns an appointment can complete it.

## How double booking is prevented

A common approach is to read the slot, check that it is free, then save it. Two requests can both pass the check at the same moment and both succeed.

This project avoids that with **one atomic database update**:

```sql
UPDATE slots SET status = 'BOOKED' WHERE id = ? AND status = 'AVAILABLE'
```

The database lets exactly one update succeed. The request that updates 0 rows receives `409 Conflict`. Cancelling an appointment sets the slot back to `AVAILABLE`.

A concurrency test fires many booking requests at one slot at the same time and checks that exactly one wins.

## API overview

Send the token from login as `Authorization: Bearer <token>`.

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a patient |
| POST | `/api/auth/login` | Public | Log in and receive a JWT |
| POST | `/api/admin/doctors` | Admin | Create a doctor account |
| GET | `/api/doctors` | Logged in | List doctors, optionally filtered by specialization |
| GET | `/api/doctors/{id}/slots?date=YYYY-MM-DD` | Logged in | Free slots for a doctor on a date |
| POST | `/api/doctor/slots` | Doctor | Publish slots for a time window |
| GET | `/api/doctor/appointments` | Doctor | List the doctor's appointments |
| POST | `/api/appointments` | Patient | Book a slot |
| GET | `/api/appointments/my` | Patient | List own appointments |
| PUT | `/api/appointments/{id}/cancel` | Patient | Cancel own appointment |
| PUT | `/api/appointments/{id}/complete` | Doctor | Complete an appointment |

Other endpoints include a health check, the current user's profile and the specialization list.

### Status codes

| Code | Meaning |
|---|---|
| 400 | Invalid input, such as a past date or an end time before the start time |
| 401 | Missing or invalid token |
| 403 | The role or ownership does not allow the action |
| 404 | Slot or appointment not found |
| 409 | Slot already taken, or the appointment is in a state that does not allow the action |

### Example

```bash
# Log in
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"patient@example.com","password":"your-password"}'

# Book slot 3
curl -X POST http://localhost:8080/api/appointments \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"slotId":3,"reason":"Check-up"}'
```

## Getting started

### Prerequisites

- Java 21
- Maven 3.9+
- MySQL 8
- Docker Desktop (for the Compose setup)

### 1. Create the databases

```sql
CREATE DATABASE hospital_db;
CREATE DATABASE hospital_test;
```

Run `db/schema.sql` against the `hospital_db` database. Hibernate schema generation is turned off for the main app. The test database is created automatically by the tests (`create-drop`).

### 2. Set environment variables

| Variable | Meaning |
|---|---|
| `DB_USER` | MySQL username (defaults to `root`) |
| `DB_PASS` | MySQL password |

Windows (Command Prompt):

```
setx DB_USER "your_user"
setx DB_PASS "your_password"
```

Open a new terminal afterwards so the values are loaded. Never commit passwords; the `.vscode` folder is ignored by Git.

### 3. Run the app

```
mvn spring-boot:run
```

The API starts on `http://localhost:8080`. Check it with `http://localhost:8080/api/health`.
Interactive API documentation is available at `http://localhost:8080/swagger-ui.html`.

### Run with Docker Compose

Copy the example environment file and start the API and MySQL:

```
Copy-Item .env.example .env
docker compose up --build
```

The local API is available at `http://localhost:8080`; Swagger UI is at `http://localhost:8080/swagger-ui.html`.
The database schema is initialized from `db/schema.sql`, and MySQL data is kept in a named volume.
The values in `.env.example` are for local development only. Keep `.env` private and use separate credentials
and a strong `JWT_SECRET` outside local development.
If port 8080 is already in use, set `APP_PORT` in `.env` to another host port, such as `8081`.

Stop the containers with `docker compose down`. The named database volume is preserved.

## Deployment (Railway)

The API runs on Railway as a Docker service, connected to a Railway MySQL database in the same project. Set these variables on the API service:

| Variable | Value |
|---|---|
| `SPRING_DATASOURCE_URL` | JDBC URL of the Railway MySQL service, for example `jdbc:mysql://<host>:<port>/<database>?useSSL=false&allowPublicKeyRetrieval=true` |
| `DB_USER` | MySQL username |
| `DB_PASS` | MySQL password |
| `JWT_SECRET` | Random string of at least 32 characters (shorter keys are rejected at startup) |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `framework`, so Swagger UI builds `https` links behind Railway's proxy |

Load the tables from `db/schema.sql` into the Railway database before the first start, then create the first admin account directly in the database (new registrations are always patients).

## Running the tests

```
mvn clean test
```

21 tests cover:

| Test class | Focus |
|---|---|
| `AppointmentServiceTest` | Booking, cancelling and completing rules, ownership, and concurrent booking of one slot |
| `SlotServiceTest` | Slot creation and validation |
| `JwtServiceTest` | Token creation and validation |

If `mvn` runs on a newer JDK than 21, set `JAVA_HOME` to a Java 21 installation first.

## Running the Robot API tests

Start the app and MySQL using the local Compose configuration:

```bash
docker compose up -d --build
```

Seed the Robot admin account into the **local Compose MySQL only**. Never run this seed against production or Railway:

```bash
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < robot-tests/seed-admin.sql
```

Install the Robot Framework dependencies and run the API tests:

```bash
python -m pip install robotframework robotframework-requests
python -m robot --outputdir robot-tests/results robot-tests
```

The HTML report is at `robot-tests/results/report.html`.

## Project structure

```
src/main/java/com/vharis/hospital
├── config        Security configuration
├── controller    REST controllers
├── dto           Request and response objects
├── entity        JPA entities and enums
├── exception     Global exception handling
├── repository    Spring Data repositories
├── security      JWT service and authentication filter
└── service       Business logic
db/schema.sql     MySQL schema
Dockerfile        API container image
docker-compose.yml API and MySQL services
```

## Roadmap

- [x] Swagger / OpenAPI documentation
- [x] Docker Compose for the app and MySQL
- [x] GitHub Actions to run the tests on every push
- [x] Deployed on Railway
- [x] Robot Framework API tests
- [ ] Flyway database migrations
- [ ] Pagination on list endpoints

## Author

Abdul Vharis A S, [LinkedIn](https://www.linkedin.com/in/abdul-vharis-a-s-589992227)

# ParkGrid Review 2 implementation

## What the supplied ZIP contained

The ZIP contained six independent Maven modules: Eureka Server, Auth, API Gateway, Parking, Booking and Billing. Eureka, gateway routing and the Auth JWT flow existed. Parking, Booking and Billing only exposed their test endpoint; no parking data model, reservation persistence or billing records existed. Auth stored its PostgreSQL password directly in application.properties, and the initial administrator used a source-code password.

## Current implementation

- Parking owns zones and slots in parkgrid_parking. Admins can create zones and slots, change the hourly tariff, and enable or disable slots. A booking-period availability query lives in Booking because that service owns reservation intervals.
- Booking owns reservations in parkgrid_booking. A reservation stores a snapshot of the zone hourly price, so later tariff changes do not change an existing booking. Check-in and completion record actual timestamps.
- Before checking overlapping reservations, Booking takes a PostgreSQL transaction advisory lock derived from the slot ID. The lock is held through the overlap query and insert. Competing instances serialize on the same key. Reserved intervals overlap when existing.startsAt < requested.endsAt and existing.endsAt > requested.startsAt; an ACTIVE session blocks the slot until completion. Cancelled and completed reservations do not block it.
- Booking resolves Parking and Billing through Eureka and Spring Cloud LoadBalancer. It forwards the caller JWT on downstream requests. If Parking or Billing is unavailable, Booking returns 503.
- Billing owns invoices in parkgrid_billing. It rounds actual duration up to whole minutes, charges ceil(hourlyRateCents * minutes / 60), stores cents as integers, and uses a unique booking ID for retry-safe invoice creation.
- Auth retains BCrypt/JWT. Admin bootstrap now requires PARKGRID_ADMIN_PASSWORD (12 or more characters); the default hard-coded password was removed. Database passwords are read from environment variables.
- Parking, Booking and Billing validate JWT signatures, expiry and role claims directly, so direct service access cannot bypass gateway token checks. Parking writes require ADMIN; Booking actions require USER or ADMIN; invoice administration requires ADMIN.
- Actuator health endpoints are exposed for service checks.

## Service ports and databases

| Service | Port | Database |
|---|---:|---|
| Gateway | 8080 | — |
| Auth | 8081 | parkgrid_auth |
| Parking | 8082 | parkgrid_parking |
| Booking | 8083 | parkgrid_booking |
| Billing | 8084 | parkgrid_billing |
| Eureka | 9000 | — |

Each application uses its own PostgreSQL database. Docker Compose runs one PostgreSQL server with four separately named databases.

## Architecture and service ownership

Client -> Gateway (8080) -> Auth, Parking, Booking or Billing.

Eureka (9000) registers every service. Booking discovers Parking and Billing through Eureka and Spring Cloud LoadBalancer. Each business service connects only to its own database.

- Auth owns user credentials, roles and JWT issuance.
- Parking owns parking_zones and parking_slots. A zone has a location and hourly rate in cents; a slot has a zone ID, label and active flag.
- Booking owns bookings. A booking records slot ID, user email, reserved start/end, rate snapshot, status, check-in and completion timestamps. Slot IDs are references, not cross-service foreign keys.
- Billing owns invoices. A unique booking ID, actual start/end, duration minutes, rate snapshot and amount cents are persisted.

## Authentication and gateway flow

1. Register creates only USER accounts and stores a BCrypt password hash.
2. Login checks the password hash and returns a signed JWT with email subject, role, issued-at and expiry claims.
3. Gateway permits registration, user login, admin login and health checks. Other client API paths require a valid bearer token.
4. Gateway validates JWT signature and expiry. Each business service repeats JWT validation, then maps the role claim to a Spring Security authority. This protects direct service ports too.
5. Parking mutations and admin reports require ADMIN. Booking data is scoped to the token subject; the service validates the forwarded token on its internal Parking/Billing calls.

## Discovery and load balancing

Services register under their spring.application.name values; Gateway routes through the Eureka service IDs. Booking's RestClient is marked LoadBalanced and uses the PARKGRID-PARKING and PARKGRID-BILLING service IDs rather than host ports. Multiple healthy instances can register under the same service ID, allowing Spring Cloud LoadBalancer to select an instance.

## Reservation and billing workflow

Booking first resolves the requested active slot through Parking and reads its current tariff. Inside a database transaction it takes a PostgreSQL advisory lock keyed by slot ID, checks overlapping RESERVED intervals (and any ACTIVE session), then inserts the reservation. The DB lock serializes the check-and-insert across Booking instances. Availability reads are advisory; the reservation operation repeats the locked check before inserting.

On check-in, Booking records the current timestamp and changes status to ACTIVE. Completion records the exit timestamp, changes status to COMPLETED, then calls Billing with actual times and the rate snapshot. Billing inserts at most one invoice per booking using a unique key plus PostgreSQL ON CONFLICT handling. A retry returns the existing invoice.

Billing example: at 1,200 cents/hour, a 61-second session rounds up to 2 billable minutes. The charge is ceil(1,200 * 2 / 60) = 40 cents.

## Test coverage and demonstration material

- Positive cases in the Postman workflow: register, login, create zone/slot, check availability, reserve, check in, complete, inspect invoice/revenue and occupancy.
- Negative cases in the collection/demo: no token, overlapping reservation. Additional expected negative checks are insufficient ADMIN role, invalid timestamps, unknown slot, duplicate registration, invalid credentials and downstream unavailability.
- Unit tests cover tariff rounding, per-minute minimum and invalid inputs.
- The PostgreSQL Testcontainers concurrency test starts two transactions against the same slot lock and overlap check. It is skipped if Docker is not available.
- Screenshot checklist: Eureka registrations; Admin zone/slot response; user token (redacted); availability result; reservation and overlap 409; active/completed booking; invoice cents and duration; occupancy and revenue reports.

## Review 1 and Review 2

Review 1 established the problem requirements, service boundaries, Eureka, Auth/JWT, and Gateway. Review 2 adds persistent parking/booking/billing data, business rules, tariff calculations, check-in/checkout, concurrency control, role checks in downstream services, inter-service communication, Docker Compose, automated unit/concurrency test code, Postman requests and demonstration documentation.

## Run with Docker Compose

1. Copy .env.example to .env and replace every sample value with local secrets.
2. From the project root, run docker compose up --build.
3. Open http://localhost:9000 to inspect Eureka. Use the Gateway at http://localhost:8080.
4. Stop with docker compose down; add -v only when you intentionally want to delete persisted PostgreSQL data.

The Compose database initialization script runs only for an empty volume. If you change database initialization or credentials after first startup, update the existing databases/roles or intentionally recreate the local volume.

## Rubric evidence and limits

1. Microservices/discovery/configuration: six separate Spring Boot modules, Eureka clients, load-balanced service lookups, separate PostgreSQL databases, Actuator health, and Docker Compose configuration. Runtime registration and Compose startup still need to be demonstrated in the target environment.
2. JWT/security: token signature and expiry validation, BCrypt credentials, USER/ADMIN authorities, admin-only Parking configuration, owner-scoped Booking endpoints, and role-protected admin reports. Auth and Gateway retain their original filters; the three business services validate the shared HMAC JWT themselves.
3. Gateway/integration: Eureka-backed Gateway routes and Booking-to-Parking/Billing calls. Downstream calls forward the bearer token and surface service failure as 503. This has not yet been exercised in a live multi-service deployment.
4. Testing/demo: Billing unit tests cover duration rounding and invalid input. A PostgreSQL Testcontainers test attempts two concurrent overlapping inserts using the same transaction-scoped advisory lock. Existing context tests are present. Test execution and runtime integration are recorded in TEST-RESULTS.md; skipped/unavailable checks are not represented as passing.

### Rubric evidence review

| Visible rubric | Evidence in this project | Evidence still needed before claiming the top band |
|---|---|---|
| Microservices, discovery and configuration | Six modular services, Eureka clients, independent databases, load-balanced RestClient lookups, health endpoints and Compose files | Start Compose, verify registrations/health and demonstrate multiple Booking/Billing instances |
| JWT authentication and security | BCrypt, signed/expiring JWTs, repeated downstream validation, USER/ADMIN checks and owner-scoped bookings | Run live 401/403 cases through Gateway and directly against protected service ports |
| Gateway and integration | Gateway Eureka routes, forwarded JWTs, Booking-to-Parking and Booking-to-Billing calls, service errors mapped to 503 | Complete a running end-to-end workflow and service outage scenario |
| Testing, validation and demonstration | Three passing tariff tests, a database concurrency test in code, Postman positive/negative requests and a demonstration script | Run concurrency test with PostgreSQL, complete endpoint/security/integration suite and save its reports |

The source and configuration target the top-band descriptions, but the available evidence does not support guaranteeing 10 marks. The unexecuted runtime and concurrency checks are material gaps.

### Known limitations

- Hibernate schema update remains enabled for this college project. Production deployments should use a reviewed migration system such as Flyway.
- Parking read endpoints expose configured zones/slots, not current reservation-aware availability. Query GET /api/bookings/availability for a slot and time window.
- No distributed transaction spans Booking and Billing. Completion is retryable and invoices are idempotent by booking ID, but callers should retry 503 responses.
- Eureka is used for discovery and load balancing. Run multiple Booking/Billing replicas behind Docker Compose scale or another orchestrator to demonstrate balancing.
- Current revenue and occupancy endpoints return aggregate totals/status counts; they do not provide time-series charts or per-facility breakdowns.
- The checked-in tests do not constitute exhaustive API and end-to-end coverage; see TEST-RESULTS.md.

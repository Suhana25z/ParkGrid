# ParkGrid — Smart Urban Mobility and Automated Parking

ParkGrid is a six-service Spring Boot system for parking setup, advance reservations, session checkout and duration-based billing.

## Modules and ports

| Module | Port | Purpose |
|---|---:|---|
| eureka-server | 9000 | Service registry |
| parkgrid-auth | 8081 | Registration, login, JWT and roles |
| parkgrid-gateway | 8080 | JWT validation and Eureka-backed API routes |
| parkgrid-parking | 8082 | Zones, slots and tariffs |
| parkgrid-booking | 8083 | Reservations, check-in, check-out and availability |
| parkgrid-billing | 8084 | Idempotent invoices and revenue summary |

Each business service owns a separate PostgreSQL database. Booking serializes reservation checks using PostgreSQL transaction advisory locks, then rejects any overlapping interval. Billing rounds actual use up to whole minutes and stores monetary values as integer cents.

## Start with Docker

1. Copy .env.example to .env, then replace all example values with strong local credentials.
2. Run docker compose up --build.
3. Send client requests through http://localhost:8080. Eureka is available at http://localhost:9000.

Use docker compose down to stop. PostgreSQL data persists in a named volume.

## Build with Maven

The individual modules include Maven wrapper scripts. With Java 21 or later, build from one module directory using the wrapper and the root POM:

    mvnw.cmd -f ..\pom.xml -DskipTests package

Maven 3.9.16 and a JDK are required. In constrained environments set MAVEN_USER_HOME and Maven's local repository to writable locations.

## Documentation and requests

- Review 2 technical notes and rubric evidence: review-2-documentation/IMPLEMENTATION.md
- API details: review-2-documentation/API.md
- Live walkthrough: review-2-documentation/DEMO.md
- Build/test record and limits: review-2-documentation/TEST-RESULTS.md
- Import the Postman collection: postman/ParkGrid-Review-2.postman_collection.json

## Security and configuration

Set JWT_SECRET to the same random value (at least 32 bytes) in Auth, Gateway, Parking, Booking and Billing. PostgreSQL credentials are set through DB_USERNAME and DB_PASSWORD. Create the initial admin by setting PARKGRID_ADMIN_EMAIL and PARKGRID_ADMIN_PASSWORD; no default admin password is stored in code.

See .env.example for Docker variables. Do not commit a real .env file or production secrets.

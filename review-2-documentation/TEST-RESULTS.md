# Test and build record

## Build

The complete Maven test reactor finished with BUILD SUCCESS using Maven 3.9.16 and Java 25.0.3 (POMs target Java 21). Surefire reported 7 tests, 0 failures, 0 errors and 1 skipped across Eureka, Auth, Gateway, Booking and Billing. Parking currently has no test classes. A separate all-module package build also completed successfully.

## Automated tests

By module: Eureka 1 passed; Auth 1 passed; Gateway 1 passed; Billing 3 passed; Booking 1 skipped. The Billing tests cover minute rounding/charge calculation and invalid timestamps/rates. Booking's PostgreSQL Testcontainers concurrency test was skipped because this environment has no Docker engine. It launches two overlapping transactions and checks that the PostgreSQL advisory lock permits only one insert when Docker is available.

The earlier Eureka/Auth JVM hang was traced to Mockito 5.23.0 being present on the test classpath. Spring Boot's Mockito test listener tried to attach Mockito's inline agent even though these context tests did not use mocks; the sandbox denied the attach pipe. Mockito was excluded from test dependencies that do not use it. The Eureka and Auth tests now exit normally and have completed Surefire reports.

Docker Compose startup, live Eureka registration, gateway routing, USER/ADMIN API checks, multiple-instance load balancing and the end-to-end workflow are still unverified here. Docker Desktop is not installed. A local PostgreSQL server is listening on port 5432, but its credentials are not available to this run. No test coverage percentage is claimed.

## Coverage

No JaCoCo measurement is configured. Coverage percentage is not available.

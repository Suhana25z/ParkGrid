package parkgrid.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import parkgrid.repository.BookingRepository;

/** Exercises the real booking reservation path concurrently against PostgreSQL. */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class BookingConcurrencyTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("eureka.client.enabled", () -> "false");
    }

    @Autowired
    BookingRepository bookings;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PlatformTransactionManager transactionManager;

    @BeforeEach
    void clearBookings() {
        bookings.deleteAll();
    }

    @Test
    void concurrentOverlappingReservationsAllowOnlyOneBooking() throws Exception {
        long slotId = 987654L;
        Instant startsAt = Instant.now().plusSeconds(120);
        Instant endsAt = startsAt.plusSeconds(3600);

        // BookingService first asks Parking for the slot details. Mock just that
        // HTTP dependency; the reservation, lock, conflict query, and insert are real.
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer parking = MockRestServiceServer.bindTo(restClientBuilder).build();
        String parkingUrl = "http://PARKGRID-PARKING/api/parking/internal/slots/" + slotId;
        String slotResponse = """
                {"id":%d,"zoneId":42,"zone":"Concurrency Test","label":"T-01","active":true,"hourlyRateCents":1200}
                """.formatted(slotId);
        parking.expect(twice(), requestTo(parkingUrl))
                .andRespond(withSuccess(slotResponse, MediaType.APPLICATION_JSON));

        BookingService bookingService = new BookingService(bookings, jdbc, restClientBuilder);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startTogether = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);

        try {
            var first = pool.submit(() -> attemptReservation(
                    bookingService, slotId, "driver-one@test.local", startsAt, endsAt, ready, startTogether));
            var second = pool.submit(() -> attemptReservation(
                    bookingService, slotId, "driver-two@test.local", startsAt, endsAt, ready, startTogether));

            assertTrue(ready.await(10, TimeUnit.SECONDS), "Both reservation workers should be ready");
            startTogether.countDown();

            int successes = (first.get(30, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(30, TimeUnit.SECONDS) ? 1 : 0);

            assertEquals(1, successes, "Exactly one overlapping reservation should succeed");
            assertEquals(1L, bookings.count(), "Only one booking row should be committed");
            parking.verify();
        } finally {
            startTogether.countDown();
            pool.shutdownNow();
        }
    }

    private boolean attemptReservation(
            BookingService service,
            long slotId,
            String email,
            Instant startsAt,
            Instant endsAt,
            CountDownLatch ready,
            CountDownLatch startTogether) throws Exception {

        ready.countDown();
        assertTrue(startTogether.await(10, TimeUnit.SECONDS), "Reservation start signal timed out");

        return new TransactionTemplate(transactionManager).execute(status -> {
            try {
                service.reserve(slotId, email, startsAt, endsAt, "Bearer test-token");
                return true;
            } catch (ResponseStatusException exception) {
                if (exception.getStatusCode().value() == 409) {
                    return false;
                }
                throw exception;
            }
        });
    }
}

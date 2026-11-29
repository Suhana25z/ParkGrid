package parkgrid.service;

import java.time.Instant;
import java.util.List;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import parkgrid.entity.*;
import parkgrid.repository.BookingRepository;

@Service
public class BookingService {
    private final BookingRepository bookings;
    private final JdbcTemplate jdbc;
    private final RestClient clients;

    public BookingService(
            BookingRepository bookings,
            JdbcTemplate jdbc,
            @LoadBalanced RestClient.Builder builder) {
        this.bookings = bookings;
        this.jdbc = jdbc;
        this.clients = builder.build();
    }

    public record SlotInfo(Long id, Long zoneId, String zone, String label,
                           boolean active, long hourlyRateCents) {}

    public record BillRequest(Long bookingId, Instant startedAt, Instant endedAt,
                              long hourlyRateCents) {}

    public record Occupancy(long reservedBookings, long activeSessions,
                            long completedBookings) {}

    @Transactional(readOnly = true)
    public boolean isAvailable(Long slotId, Instant starts, Instant ends,
                               String authorization) {
        if (starts == null || ends == null || !starts.isBefore(ends)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid time range");
        }

        try {
            clients.get()
                    .uri("http://PARKGRID-PARKING/api/parking/internal/slots/{id}", slotId)
                    .header("Authorization", authorization)
                    .retrieve()
                    .body(SlotInfo.class);
        } catch (org.springframework.web.client.RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Parking slot not found");
            }
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Parking service unavailable");
        } catch (org.springframework.web.client.ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Parking service unavailable");
        }

        return !bookings.hasConflict(slotId, starts, ends);
    }

    @Transactional(readOnly = true)
    public Occupancy occupancy() {
        return new Occupancy(
                bookings.countByStatus(BookingStatus.RESERVED),
                bookings.countByStatus(BookingStatus.ACTIVE),
                bookings.countByStatus(BookingStatus.COMPLETED));
    }

    @Transactional
    public Booking reserve(Long slotId, String email, Instant starts, Instant ends,
                           String authorization) {
        if (starts == null || ends == null || !starts.isBefore(ends)
                || !starts.isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reservation period must be future and have positive duration");
        }

        SlotInfo slot;
        try {
            slot = clients.get()
                    .uri("http://PARKGRID-PARKING/api/parking/internal/slots/{id}", slotId)
                    .header("Authorization", authorization)
                    .retrieve()
                    .body(SlotInfo.class);
        } catch (org.springframework.web.client.RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Parking slot not found");
            }
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Parking service unavailable");
        } catch (org.springframework.web.client.ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Parking service unavailable");
        }

        // PostgreSQL transaction-scoped advisory lock serializes checks for this slot across instances.
        jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) connection -> {
            try (var statement =
                         connection.prepareStatement("select pg_advisory_xact_lock(hashtext(?))")) {
                statement.setString(1, slotId.toString());
                statement.execute();
            }
            return null;
        });

        boolean conflict = bookings.hasConflict(slotId, starts, ends);
        if (conflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Slot is already reserved for an overlapping period");
        }

        return bookings.save(
                new Booking(slotId, email, starts, ends, slot.hourlyRateCents()));
    }

    @Transactional
    public Booking cancel(Long id, String email) {
        Booking booking = owned(id, email);
        if (booking.getStatus() != BookingStatus.RESERVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only a reserved booking can be cancelled");
        }
        booking.cancel();
        return booking;
    }

    @Transactional
    public Booking checkIn(Long id, String email) {
        Booking booking = owned(id, email);
        if (booking.getStatus() != BookingStatus.RESERVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Booking is not reserved");
        }

        Instant now = Instant.now();
        if (now.isBefore(booking.getStartsAt()) || now.isAfter(booking.getEndsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Outside reservation window");
        }

        booking.checkIn(now);
        return booking;
    }

    @Transactional
    public Object complete(Long id, String email, String authorization) {
        Booking booking = owned(id, email);
        if (booking.getStatus() != BookingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Booking is not active");
        }

        Instant exit = Instant.now();
        booking.complete(exit);

        try {
            return clients.post()
                    .uri("http://PARKGRID-BILLING/api/billing/internal/invoices")
                    .header("Authorization", authorization)
                    .body(new BillRequest(
                            id,
                            booking.getCheckedInAt(),
                            exit,
                            booking.getHourlyRateCents()))
                    .retrieve()
                    .body(Object.class);
        } catch (org.springframework.web.client.RestClientResponseException
                 | org.springframework.web.client.ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Billing service unavailable; retry completion");
        }
    }

    @Transactional(readOnly = true)
    public List<Booking> mine(String email) {
        return bookings.findByUserEmailOrderByStartsAtDesc(email);
    }

    @Transactional(readOnly = true)
    public Booking owned(Long id, String email) {
        return bookings.findById(id)
                .filter(booking -> booking.getUserEmail().equals(email))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Booking not found"));
    }
}
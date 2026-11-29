package parkgrid.repository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import parkgrid.entity.Booking;
public interface BookingRepository extends JpaRepository<Booking,Long> {
    @org.springframework.data.jpa.repository.Query("""
        select case when count(b) > 0 then true else false end from Booking b
        where b.slotId = :slotId and
          (b.status = parkgrid.entity.BookingStatus.ACTIVE or
           (b.status = parkgrid.entity.BookingStatus.RESERVED and b.startsAt < :endsAt and b.endsAt > :startsAt))
        """)
    boolean hasConflict(@org.springframework.data.repository.query.Param("slotId") Long slotId,
                        @org.springframework.data.repository.query.Param("startsAt") Instant startsAt,
                        @org.springframework.data.repository.query.Param("endsAt") Instant endsAt);
    List<Booking> findByUserEmailOrderByStartsAtDesc(String email);
    long countByStatus(parkgrid.entity.BookingStatus status);
}

package parkgrid.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import parkgrid.entity.Invoice;
public interface InvoiceRepository extends JpaRepository<Invoice,Long>{
 Optional<Invoice> findByBookingId(Long bookingId);
 @org.springframework.data.jpa.repository.Modifying
 @org.springframework.data.jpa.repository.Query(value="""
   insert into invoices (booking_id, started_at, ended_at, duration_minutes, hourly_rate_cents, amount_cents)
   values (:bookingId, :startedAt, :endedAt, :minutes, :rate, :amount)
   on conflict (booking_id) do nothing
   """,nativeQuery=true)
 int insertIfAbsent(@org.springframework.data.repository.query.Param("bookingId") Long bookingId,
                    @org.springframework.data.repository.query.Param("startedAt") java.time.Instant startedAt,
                    @org.springframework.data.repository.query.Param("endedAt") java.time.Instant endedAt,
                    @org.springframework.data.repository.query.Param("minutes") long minutes,
                    @org.springframework.data.repository.query.Param("rate") long rate,
                    @org.springframework.data.repository.query.Param("amount") long amount);
 @org.springframework.data.jpa.repository.Query("select coalesce(sum(i.amountCents),0) from Invoice i")
 Long totalRevenueCents();
}

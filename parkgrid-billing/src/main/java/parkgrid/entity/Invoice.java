package parkgrid.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="invoices",uniqueConstraints=@UniqueConstraint(name="uk_invoice_booking",columnNames="booking_id"))
public class Invoice {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="booking_id",nullable=false,unique=true) private Long bookingId;
    @Column(nullable=false) private Instant startedAt;
    @Column(nullable=false) private Instant endedAt;
    @Column(nullable=false) private long durationMinutes;
    @Column(nullable=false) private long amountCents;
    @Column(nullable=false) private long hourlyRateCents;
    protected Invoice(){}
    public Invoice(Long bookingId,Instant start,Instant end,long minutes,long rate,long amount){
        this.bookingId=bookingId;this.startedAt=start;this.endedAt=end;this.durationMinutes=minutes;this.hourlyRateCents=rate;this.amountCents=amount;
    }
    public Long getId(){return id;} public Long getBookingId(){return bookingId;} public Instant getStartedAt(){return startedAt;}
    public Instant getEndedAt(){return endedAt;} public long getDurationMinutes(){return durationMinutes;}
    public long getAmountCents(){return amountCents;} public long getHourlyRateCents(){return hourlyRateCents;}
}

package parkgrid.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="bookings", indexes={
    @Index(name="idx_booking_slot_period", columnList="slot_id, starts_at, ends_at"),
    @Index(name="idx_booking_user", columnList="user_email")
})
public class Booking {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="slot_id",nullable=false) private Long slotId;
    @Column(name="user_email",nullable=false) private String userEmail;
    @Column(name="starts_at",nullable=false) private Instant startsAt;
    @Column(name="ends_at",nullable=false) private Instant endsAt;
    @Column(name="hourly_rate_cents",nullable=false) private long hourlyRateCents;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private BookingStatus status=BookingStatus.RESERVED;
    private Instant checkedInAt;
    private Instant completedAt;
    protected Booking() {}
    public Booking(Long slotId,String userEmail,Instant startsAt,Instant endsAt,long rate) {
        this.slotId=slotId;this.userEmail=userEmail;this.startsAt=startsAt;this.endsAt=endsAt;this.hourlyRateCents=rate;
    }
    public Long getId(){return id;} public Long getSlotId(){return slotId;} public String getUserEmail(){return userEmail;}
    public Instant getStartsAt(){return startsAt;} public Instant getEndsAt(){return endsAt;}
    public long getHourlyRateCents(){return hourlyRateCents;} public BookingStatus getStatus(){return status;}
    public Instant getCheckedInAt(){return checkedInAt;} public Instant getCompletedAt(){return completedAt;}
    public void checkIn(Instant at){checkedInAt=at;status=BookingStatus.ACTIVE;}
    public void complete(Instant at){completedAt=at;status=BookingStatus.COMPLETED;}
    public void cancel(){status=BookingStatus.CANCELLED;}
}

package parkgrid.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

@Entity
@Table(name = "parking_zones")
public class ParkingZone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Column(nullable = false, unique = true)
    private String name;
    @NotBlank @Column(nullable = false)
    private String location;
    @PositiveOrZero @Column(nullable = false)
    private long hourlyRateCents;
    protected ParkingZone() {}
    public ParkingZone(String name, String location, long hourlyRateCents) {
        this.name = name; this.location = location; this.hourlyRateCents = hourlyRateCents;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public long getHourlyRateCents() { return hourlyRateCents; }
    public void setName(String name) { this.name = name; }
    public void setLocation(String location) { this.location = location; }
    public void setHourlyRateCents(long rate) { this.hourlyRateCents = rate; }
}

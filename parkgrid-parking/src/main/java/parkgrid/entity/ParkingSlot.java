package parkgrid.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "parking_slots", uniqueConstraints =
        @UniqueConstraint(name = "uk_slot_zone_label", columnNames = {"zone_id", "label"}))
public class ParkingSlot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id", nullable = false)
    private ParkingZone zone;
    @Column(nullable = false)
    private String label;
    @Column(nullable = false)
    private boolean active = true;
    protected ParkingSlot() {}
    public ParkingSlot(ParkingZone zone, String label) { this.zone = zone; this.label = label; }
    public Long getId() { return id; }
    public ParkingZone getZone() { return zone; }
    public String getLabel() { return label; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

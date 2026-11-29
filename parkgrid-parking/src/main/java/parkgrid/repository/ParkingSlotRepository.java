package parkgrid.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import parkgrid.entity.ParkingSlot;
public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {
    List<ParkingSlot> findByZoneIdAndActiveTrue(Long zoneId);
}

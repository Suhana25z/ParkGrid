package parkgrid.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import parkgrid.entity.ParkingZone;
public interface ParkingZoneRepository extends JpaRepository<ParkingZone, Long> {}

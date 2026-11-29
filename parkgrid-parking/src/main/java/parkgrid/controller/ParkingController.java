
package parkgrid.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import parkgrid.entity.ParkingSlot;
import parkgrid.entity.ParkingZone;
import parkgrid.repository.ParkingSlotRepository;
import parkgrid.repository.ParkingZoneRepository;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    private final ParkingZoneRepository zones;
    private final ParkingSlotRepository slots;

    public ParkingController(
            ParkingZoneRepository zones,
            ParkingSlotRepository slots) {

        this.zones = zones;
        this.slots = slots;
    }

    // Request DTOs

    public record ZoneRequest(
            @NotBlank String name,
            @NotBlank String location,
            @PositiveOrZero long hourlyRateCents) {
    }

    public record SlotRequest(
            @NotNull Long zoneId,
            @NotBlank String label) {
    }

    public record TariffRequest(
            @PositiveOrZero long hourlyRateCents) {
    }

    public record SlotStateRequest(boolean active) {
    }

    // Response DTO

    public record SlotView(
            Long id,
            Long zoneId,
            String zone,
            String label,
            boolean active,
            long hourlyRateCents) {

        static SlotView of(ParkingSlot s) {
            return new SlotView(
                    s.getId(),
                    s.getZone().getId(),
                    s.getZone().getName(),
                    s.getLabel(),
                    s.isActive(),
                    s.getZone().getHourlyRateCents()
            );
        }
    }

    // Create Parking Zone

    @PostMapping("/zones")
    @ResponseStatus(HttpStatus.CREATED)
    public ParkingZone createZone(
            @Valid @RequestBody ZoneRequest r) {

        return zones.save(
                new ParkingZone(
                        r.name(),
                        r.location(),
                        r.hourlyRateCents()
                )
        );
    }

    // Update Zone Tariff

    @PatchMapping("/zones/{zoneId}/tariff")
    public ParkingZone setTariff(
            @PathVariable Long zoneId,
            @Valid @RequestBody TariffRequest r) {

        ParkingZone z = zones.findById(zoneId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Zone not found"
                        )
                );

        z.setHourlyRateCents(r.hourlyRateCents());

        return zones.save(z);
    }

    // Get All Parking Zones

    @GetMapping("/zones")
    public List<ParkingZone> zones() {
        return zones.findAll();
    }

    // Create Parking Slot

    @PostMapping("/slots")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SlotView createSlot(
            @Valid @RequestBody SlotRequest r) {

        ParkingZone zone = zones.findById(r.zoneId())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Zone not found"
                        )
                );

        ParkingSlot savedSlot =
                slots.save(new ParkingSlot(zone, r.label()));

        return SlotView.of(savedSlot);
    }

    // Get Active Slots in a Zone

    @GetMapping("/zones/{zoneId}/slots")
    @Transactional(readOnly = true)
    public List<SlotView> slots(
            @PathVariable Long zoneId) {

        if (!zones.existsById(zoneId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Zone not found"
            );
        }

        return slots.findByZoneIdAndActiveTrue(zoneId)
                .stream()
                .map(SlotView::of)
                .toList();
    }

    // Internal Service-to-Service Slot Lookup

    @GetMapping("/internal/slots/{slotId}")
    @Transactional(readOnly = true)
    public SlotView slot(
            @PathVariable Long slotId) {

        return slots.findById(slotId)
                .filter(ParkingSlot::isActive)
                .map(SlotView::of)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Active slot not found"
                        )
                );
    }

    // Activate or Deactivate Parking Slot

    @PatchMapping("/slots/{slotId}")
    @Transactional
    public SlotView setActive(
            @PathVariable Long slotId,
            @Valid @RequestBody SlotStateRequest r) {

        ParkingSlot slot = slots.findById(slotId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Slot not found"
                        )
                );

        slot.setActive(r.active());

        ParkingSlot updatedSlot = slots.save(slot);

        return SlotView.of(updatedSlot);
    }
}

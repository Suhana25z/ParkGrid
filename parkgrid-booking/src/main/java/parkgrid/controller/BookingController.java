package parkgrid.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestHeader;
import parkgrid.entity.Booking;
import parkgrid.service.BookingService;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;
    public BookingController(BookingService service){this.service=service;}
    public record ReserveRequest(@NotNull Long slotId,@NotNull @Future Instant startsAt,@NotNull Instant endsAt){}
    public record AvailabilityRequest(@NotNull Long slotId,@NotNull @Future Instant startsAt,@NotNull Instant endsAt){}
    @GetMapping("/availability")
    public java.util.Map<String,Object> availability(@Valid @ModelAttribute AvailabilityRequest r,@RequestHeader("Authorization") String authorization){
        return java.util.Map.of("slotId",r.slotId(),"available",service.isAvailable(r.slotId(),r.startsAt(),r.endsAt(),authorization));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Booking reserve(@Valid @RequestBody ReserveRequest r,Authentication auth,@RequestHeader("Authorization") String authorization){
        return service.reserve(r.slotId(),auth.getName(),r.startsAt(),r.endsAt(),authorization);
    }
    @GetMapping public List<Booking> mine(Authentication auth){return service.mine(auth.getName());}
    @PostMapping("/{id}/cancel") public Booking cancel(@PathVariable Long id,Authentication auth){return service.cancel(id,auth.getName());}
    @PostMapping("/{id}/check-in") public Booking checkIn(@PathVariable Long id,Authentication auth){return service.checkIn(id,auth.getName());}
    @PostMapping("/{id}/complete") public Object complete(@PathVariable Long id,Authentication auth,@RequestHeader("Authorization") String authorization){return service.complete(id,auth.getName(),authorization);}
    @GetMapping("/admin/occupancy") public BookingService.Occupancy occupancy(){return service.occupancy();}
}

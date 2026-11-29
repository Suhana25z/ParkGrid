package parkgrid.service;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import parkgrid.entity.Invoice;
import parkgrid.repository.InvoiceRepository;
@Service
public class BillingService {
    private final InvoiceRepository invoices;
    public BillingService(InvoiceRepository invoices){this.invoices=invoices;}
    public record BillRequest(Long bookingId,Instant startedAt,Instant endedAt,long hourlyRateCents){}
    @Transactional
    public Invoice create(BillRequest r){
        if(r.bookingId()==null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid billing input");
        var prior=invoices.findByBookingId(r.bookingId());
        if(prior.isPresent()) return prior.get();
        TariffCalculator.Charge charge;
        try { charge=TariffCalculator.calculate(r.startedAt(),r.endedAt(),r.hourlyRateCents()); }
        catch(IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid billing input"); }
        invoices.insertIfAbsent(r.bookingId(),r.startedAt(),r.endedAt(),charge.durationMinutes(),r.hourlyRateCents(),charge.amountCents());
        return invoices.findByBookingId(r.bookingId()).orElseThrow(() ->
                new IllegalStateException("Invoice insert did not produce a record"));
    }
}

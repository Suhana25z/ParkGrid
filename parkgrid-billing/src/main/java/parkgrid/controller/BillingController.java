package parkgrid.controller;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import parkgrid.entity.Invoice;
import parkgrid.repository.InvoiceRepository;
import parkgrid.service.BillingService;
@RestController @RequestMapping("/api/billing")
public class BillingController {
    private final BillingService service; private final InvoiceRepository invoices;
    public BillingController(BillingService service,InvoiceRepository invoices){this.service=service;this.invoices=invoices;}
    @PostMapping("/internal/invoices") public Invoice create(@RequestBody BillingService.BillRequest r){return service.create(r);}
    @GetMapping("/invoices/{bookingId}") public Invoice invoice(@PathVariable Long bookingId){return invoices.findByBookingId(bookingId)
            .orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Invoice not found"));}
    @GetMapping("/invoices") public List<Invoice> invoices(){return invoices.findAll();}
    @GetMapping("/admin/revenue") public java.util.Map<String,Long> revenue(){
        return java.util.Map.of("invoiceCount",invoices.count(),"revenueCents",invoices.totalRevenueCents());
    }
}

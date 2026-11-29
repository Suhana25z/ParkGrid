package parkgrid.service;
import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;
class TariffCalculatorTest {
    private final Instant start=Instant.parse("2026-01-01T10:00:00Z");
    @Test void roundsPartialMinutesUpAndCalculatesCents() {
        var bill=TariffCalculator.calculate(start,start.plusSeconds(61),1200);
        assertEquals(2,bill.durationMinutes());
        assertEquals(40,bill.amountCents());
    }
    @Test void roundsOnePartialMinuteToOneMinute() {
        assertEquals(20,TariffCalculator.calculate(start,start.plusSeconds(1),1200).amountCents());
    }
    @Test void rejectsInvalidTimestampsAndRates() {
        assertThrows(IllegalArgumentException.class,()->TariffCalculator.calculate(start,start,1200));
        assertThrows(IllegalArgumentException.class,()->TariffCalculator.calculate(start,start.plusSeconds(2),-1));
    }
}

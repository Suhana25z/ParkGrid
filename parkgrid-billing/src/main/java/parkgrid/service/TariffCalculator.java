package parkgrid.service;
import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
public final class TariffCalculator {
    private TariffCalculator() {}
    public record Charge(long durationMinutes,long amountCents) {}
    public static Charge calculate(Instant start,Instant end,long hourlyRateCents) {
        if(start==null || end==null || !start.isBefore(end) || hourlyRateCents<0)
            throw new IllegalArgumentException("Invalid billing input");
        long seconds=Duration.between(start,end).getSeconds();
        long minutes=Math.max(1,(seconds+59)/60);
        long cents=BigInteger.valueOf(hourlyRateCents).multiply(BigInteger.valueOf(minutes))
                .add(BigInteger.valueOf(59)).divide(BigInteger.valueOf(60)).longValueExact();
        return new Charge(minutes,cents);
    }
}

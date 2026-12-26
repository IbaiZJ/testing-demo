package hr.lendit.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class LateFeeCalculator {

    public static final int FREE_DAYS = 14;
    public static final BigDecimal FEE_PER_DAY = new BigDecimal("0.50");
    public static final BigDecimal MAX_FEE = new BigDecimal("10.00");

    private LateFeeCalculator() {}

    public static BigDecimal calculate(LocalDate lentOn, LocalDate returnedOn) {
        if (returnedOn.isBefore(lentOn)) {
            throw new IllegalArgumentException("Return date cannot be before the lending date.");
        }
        long daysLate = ChronoUnit.DAYS.between(lentOn, returnedOn) - FREE_DAYS;
        if (daysLate <= 0) {
            return BigDecimal.ZERO;
        }
        return FEE_PER_DAY.multiply(BigDecimal.valueOf(daysLate)).min(MAX_FEE);
    }
}

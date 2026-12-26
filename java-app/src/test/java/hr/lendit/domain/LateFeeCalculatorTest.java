package hr.lendit.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Tag("unit")
class LateFeeCalculatorTest {

    private static final LocalDate LENT_ON = LocalDate.of(2026, 1, 1);

    @ParameterizedTest(name = "{0} days kept -> fee {1}")
    @CsvSource({
            "0,   0.00",
            "14,  0.00",   // last free day
            "15,  0.50",   // first day with a fee
            "20,  3.00",
            "33,  9.50",   // last day below the cap
            "34,  10.00",  // cap reached exactly
            "100, 10.00"   // cap holds
    })
    void feeDependsOnTheNumberOfDaysKept(int daysKept, BigDecimal expectedFee) {
        BigDecimal fee = LateFeeCalculator.calculate(LENT_ON, LENT_ON.plusDays(daysKept));

        assertThat(fee).isEqualByComparingTo(expectedFee);
    }

    @Test
    void returningBeforeLendingIsRejected() {
        assertThatThrownBy(() -> LateFeeCalculator.calculate(LENT_ON, LENT_ON.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

package hr.lendit.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    @Mock ItemRepository items;
    @Mock LoanRepository loans;

    private final Clock clock = Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC);
    private LoanService service;

    @BeforeEach
    void setUp() {
        service = new LoanService(items, loans, clock);
    }

    @Test
    void lend_marksTheItemAsUnavailableAndCreatesALoan() {
        // Arrange
        when(items.findById(1L)).thenReturn(Optional.of(new Item(1, "Drill", true)));
        when(loans.countActiveByBorrower("ana")).thenReturn(0L);
        when(loans.add(1L, "ana", TODAY)).thenReturn(new Loan(7, 1, "ana", TODAY, null));

        // Act
        Loan loan = service.lend(1L, "ana");

        // Assert
        assertThat(loan.id()).isEqualTo(7);
        verify(items).update(new Item(1, "Drill", false));
    }

    @Test
    void lend_throwsWhenTheItemDoesNotExist() {
        when(items.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.lend(99L, "ana"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void lend_throwsWhenTheItemIsAlreadyLentOut() {
        when(items.findById(1L)).thenReturn(Optional.of(new Item(1, "Drill", false)));

        assertThatThrownBy(() -> service.lend(1L, "ana"))
                .isInstanceOf(RuleViolationException.class);
        verify(loans, never()).add(anyLong(), any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void lend_rejectsABlankBorrower(String borrower) {
        assertThatThrownBy(() -> service.lend(1L, borrower))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lend_rejectsAFourthActiveLoan() {
        // Arrange
        when(items.findById(1L)).thenReturn(Optional.of(new Item(1, "Drill", true)));
        when(loans.countActiveByBorrower("ana")).thenReturn(3L);

        // Act + Assert
        assertThatThrownBy(() -> service.lend(1L, "ana"))
                .isInstanceOf(RuleViolationException.class);
    }

    @Test
    void lend_rejectsANullBorrower() {
        assertThatThrownBy(() -> service.lend(1L, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lend_allowsAThirdActiveLoan() {
        // Arrange
        Loan created = new Loan(7, 1, "ana", TODAY, null);
        when(items.findById(1L)).thenReturn(Optional.of(new Item(1, "Drill", true)));
        when(loans.countActiveByBorrower("ana")).thenReturn(2L);
        when(loans.add(1L, "ana", TODAY)).thenReturn(created);

        // Act
        Loan loan = service.lend(1L, "ana");

        // Assert
        assertThat(loan).isEqualTo(created);
    }

    @Test
    void returnLoan_makesTheItemAvailable() {
        // Arrange
        givenAnActiveLoanSince(TODAY.minusDays(1));

        // Act
        service.returnLoan(7L);

        // Assert
        verify(items).update(new Item(1, "Drill", true));
    }

    @Test
    void returnLoan_hasNoFeeWithin14Days() {
        // Arrange
        givenAnActiveLoanSince(TODAY.minusDays(14));

        // Act
        ReturnResult result = service.returnLoan(7L);

        // Assert
        assertThat(result.lateFee()).isEqualByComparingTo("0.00");
    }

    @Test
    void returnLoan_chargesAFeeAfter20Days() {
        // Arrange
        givenAnActiveLoanSince(TODAY.minusDays(20));

        // Act
        ReturnResult result = service.returnLoan(7L);

        // Assert
        assertThat(result.lateFee()).isEqualByComparingTo("3.00");
    }

    @Test
    void returnLoan_throwsWhenTheLoanDoesNotExist() {
        when(loans.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.returnLoan(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void returnLoan_throwsWhenAlreadyReturned() {
        Loan returned = new Loan(7, 1, "ana", TODAY.minusDays(5), TODAY.minusDays(1));
        when(loans.findById(7L)).thenReturn(Optional.of(returned));

        assertThatThrownBy(() -> service.returnLoan(7L))
                .isInstanceOf(RuleViolationException.class);
    }

    /** Loan 7: Ana has item 1 (Drill) since the given date and has not returned it. */
    private void givenAnActiveLoanSince(LocalDate lentOn) {
        when(loans.findById(7L)).thenReturn(Optional.of(new Loan(7, 1, "ana", lentOn, null)));
        when(items.findById(1L)).thenReturn(Optional.of(new Item(1, "Drill", false)));
    }
}

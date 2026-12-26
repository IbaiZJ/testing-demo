package hr.lendit.domain;

import java.time.LocalDate;
import java.util.Optional;

public interface LoanRepository {
    Optional<Loan> findById(long id);
    Loan add(long itemId, String borrower, LocalDate lentOn);
    void update(Loan loan);
    long countActiveByBorrower(String borrower);
}

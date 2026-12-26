package hr.lendit.infrastructure;

import hr.lendit.domain.Loan;
import hr.lendit.domain.LoanRepository;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryLoanRepository implements LoanRepository {

    private final Map<Long, Loan> loans = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong();

    @Override public Optional<Loan> findById(long id) { return Optional.ofNullable(loans.get(id)); }

    @Override public Loan add(long itemId, String borrower, LocalDate lentOn) {
        Loan loan = new Loan(nextId.incrementAndGet(), itemId, borrower, lentOn, null);
        loans.put(loan.id(), loan);
        return loan;
    }

    @Override public void update(Loan loan) { loans.put(loan.id(), loan); }

    @Override public long countActiveByBorrower(String borrower) {
        return loans.values().stream()
                .filter(l -> l.borrower().equals(borrower) && l.returnedOn() == null)
                .count();
    }
}

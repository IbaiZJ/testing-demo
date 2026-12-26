package hr.lendit.domain;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class LoanService {

    /** A borrower who already has this many active loans cannot lend another item. */
    public static final int MAX_ACTIVE_LOANS = 3;

    private final ItemRepository items;
    private final LoanRepository loans;
    private final Clock clock;

    public LoanService(ItemRepository items, LoanRepository loans, Clock clock) {
        this.items = items;
        this.loans = loans;
        this.clock = clock;
    }

    public Loan lend(long itemId, String borrower) {
        if (borrower == null || borrower.isBlank()) {
            throw new IllegalArgumentException("Borrower is required.");
        }
        Item item = items.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item " + itemId + " not found."));

        if (!item.available()) {
            throw new RuleViolationException("Item is already lent out.");
        }
        if (loans.countActiveByBorrower(borrower) >= MAX_ACTIVE_LOANS) {
            throw new RuleViolationException(borrower + " already has " + MAX_ACTIVE_LOANS + " active loans.");
        }

        items.update(new Item(item.id(), item.name(), false));
        return loans.add(itemId, borrower, LocalDate.now(clock));
    }

    public ReturnResult returnLoan(long loanId) {
        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new NotFoundException("Loan " + loanId + " not found."));

        if (loan.returnedOn() != null) {
            throw new RuleViolationException("Loan is already returned.");
        }

        LocalDate today = LocalDate.now(clock);
        Loan returned = new Loan(loan.id(), loan.itemId(), loan.borrower(), loan.lentOn(), today);
        loans.update(returned);

        Item item = items.findById(loan.itemId())
                .orElseThrow(() -> new NotFoundException("Item " + loan.itemId() + " not found."));
        items.update(new Item(item.id(), item.name(), true));

        return new ReturnResult(returned, LateFeeCalculator.calculate(loan.lentOn(), today));
    }
}

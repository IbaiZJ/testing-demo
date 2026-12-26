package hr.lendit.domain;

import java.time.LocalDate;

public record Loan(long id, long itemId, String borrower, LocalDate lentOn, LocalDate returnedOn) {}

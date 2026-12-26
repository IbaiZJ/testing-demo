package hr.lendit.domain;

import java.math.BigDecimal;

public record ReturnResult(Loan loan, BigDecimal lateFee) {}

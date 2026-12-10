package com.akhil.library.loan.error;

public class LoanNotFoundException extends RuntimeException {

    public LoanNotFoundException(Long loanId) {
        super("Loan with id " + loanId + " was not found");
    }
}

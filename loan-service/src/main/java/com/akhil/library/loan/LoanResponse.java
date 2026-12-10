package com.akhil.library.loan;

import java.time.LocalDate;

public record LoanResponse(
        Long id,
        Long bookId,
        String bookTitle,
        String memberId,
        LocalDate borrowedOn,
        LocalDate dueOn,
        LocalDate returnedOn,
        LoanStatus status,
        boolean overdue) {

    public static LoanResponse from(Loan loan, LocalDate today) {
        return new LoanResponse(
                loan.getId(),
                loan.getBookId(),
                loan.getBookTitle(),
                loan.getMemberId(),
                loan.getBorrowedOn(),
                loan.getDueOn(),
                loan.getReturnedOn(),
                loan.getStatus(),
                loan.isOverdue(today));
    }
}

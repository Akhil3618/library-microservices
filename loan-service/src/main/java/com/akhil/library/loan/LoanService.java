package com.akhil.library.loan;

import com.akhil.library.loan.client.BookClient;
import com.akhil.library.loan.client.BookSummary;
import com.akhil.library.loan.error.BusinessRuleException;
import com.akhil.library.loan.error.LoanNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LoanService {

    static final int LOAN_PERIOD_DAYS = 14;
    static final int MAX_ACTIVE_LOANS = 3;

    private static final Logger log = LoggerFactory.getLogger(LoanService.class);

    private final LoanRepository loanRepository;
    private final BookClient bookClient;
    private final Clock clock;

    public LoanService(LoanRepository loanRepository, BookClient bookClient, Clock clock) {
        this.loanRepository = loanRepository;
        this.bookClient = bookClient;
        this.clock = clock;
    }

    /**
     * Checks the member's limits locally, asks book-service for a copy, then saves the loan.
     * If saving fails after the copy was taken, the copy is handed back (a simple compensating action).
     */
    @Transactional
    public LoanResponse borrow(BorrowRequest request) {
        String memberId = request.memberId();
        if (loanRepository.countByMemberIdAndStatus(memberId, LoanStatus.ACTIVE) >= MAX_ACTIVE_LOANS) {
            throw new BusinessRuleException("Member " + memberId + " already has " + MAX_ACTIVE_LOANS + " active loans");
        }
        if (loanRepository.existsByMemberIdAndBookIdAndStatus(memberId, request.bookId(), LoanStatus.ACTIVE)) {
            throw new BusinessRuleException("Member " + memberId + " already has this book");
        }

        BookSummary book = bookClient.checkout(request.bookId());
        try {
            LocalDate today = LocalDate.now(clock);
            Loan loan = new Loan(book.id(), book.title(), memberId, today, today.plusDays(LOAN_PERIOD_DAYS));
            return LoanResponse.from(loanRepository.saveAndFlush(loan), today);
        } catch (RuntimeException e) {
            log.warn("Saving the loan failed, returning the copy of book {} to book-service", book.id());
            try {
                bookClient.returnCopy(book.id());
            } catch (RuntimeException compensationFailure) {
                e.addSuppressed(compensationFailure);
            }
            throw e;
        }
    }

    @Transactional
    public LoanResponse returnBook(Long loanId) {
        Loan loan = findLoan(loanId);
        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new BusinessRuleException("Loan " + loanId + " was already returned");
        }
        bookClient.returnCopy(loan.getBookId());
        LocalDate today = LocalDate.now(clock);
        loan.markReturned(today);
        return LoanResponse.from(loan, today);
    }

    public LoanResponse getById(Long loanId) {
        return LoanResponse.from(findLoan(loanId), LocalDate.now(clock));
    }

    public List<LoanResponse> list(String memberId) {
        LocalDate today = LocalDate.now(clock);
        List<Loan> loans = (memberId == null || memberId.isBlank())
                ? loanRepository.findAllByOrderByBorrowedOnDesc()
                : loanRepository.findByMemberIdOrderByBorrowedOnDesc(memberId);
        return loans.stream().map(loan -> LoanResponse.from(loan, today)).toList();
    }

    private Loan findLoan(Long loanId) {
        return loanRepository.findById(loanId).orElseThrow(() -> new LoanNotFoundException(loanId));
    }
}

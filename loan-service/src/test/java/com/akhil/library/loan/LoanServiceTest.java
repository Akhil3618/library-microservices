package com.akhil.library.loan;

import com.akhil.library.loan.client.BookClient;
import com.akhil.library.loan.client.BookSummary;
import com.akhil.library.loan.error.BookServiceUnavailableException;
import com.akhil.library.loan.error.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 2);

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private BookClient bookClient;

    private LoanService loanService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-03-02T10:00:00Z"), ZoneOffset.UTC);
        loanService = new LoanService(loanRepository, bookClient, fixedClock);
    }

    @Test
    void borrowTakesACopyAndCreatesALoanDueInFourteenDays() {
        when(bookClient.checkout(1L)).thenReturn(new BookSummary(1L, "Effective Java", 2));
        when(loanRepository.saveAndFlush(any(Loan.class))).thenAnswer(call -> call.getArgument(0));

        LoanResponse loan = loanService.borrow(new BorrowRequest(1L, "M-101"));

        assertThat(loan.bookTitle()).isEqualTo("Effective Java");
        assertThat(loan.borrowedOn()).isEqualTo(TODAY);
        assertThat(loan.dueOn()).isEqualTo(TODAY.plusDays(14));
        assertThat(loan.status()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loan.overdue()).isFalse();
    }

    @Test
    void memberCannotHaveMoreThanThreeActiveLoans() {
        when(loanRepository.countByMemberIdAndStatus("M-101", LoanStatus.ACTIVE)).thenReturn(3L);

        assertThatThrownBy(() -> loanService.borrow(new BorrowRequest(1L, "M-101")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3 active loans");
        verify(bookClient, never()).checkout(anyLong());
    }

    @Test
    void memberCannotBorrowTheSameBookTwice() {
        when(loanRepository.existsByMemberIdAndBookIdAndStatus("M-101", 1L, LoanStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> loanService.borrow(new BorrowRequest(1L, "M-101")))
                .isInstanceOf(BusinessRuleException.class);
        verify(bookClient, never()).checkout(anyLong());
    }

    @Test
    void copyIsHandedBackWhenTheLoanCannotBeSaved() {
        when(bookClient.checkout(1L)).thenReturn(new BookSummary(1L, "Effective Java", 2));
        when(loanRepository.saveAndFlush(any(Loan.class))).thenThrow(new DataIntegrityViolationException("db down"));

        assertThatThrownBy(() -> loanService.borrow(new BorrowRequest(1L, "M-101")))
                .isInstanceOf(DataIntegrityViolationException.class);
        verify(bookClient).returnCopy(1L);
    }

    @Test
    void returnPutsTheCopyBackAndClosesTheLoan() {
        Loan loan = new Loan(1L, "Effective Java", "M-101", TODAY.minusDays(20), TODAY.minusDays(6));
        when(loanRepository.findById(7L)).thenReturn(Optional.of(loan));

        LoanResponse returned = loanService.returnBook(7L);

        verify(bookClient).returnCopy(1L);
        assertThat(returned.status()).isEqualTo(LoanStatus.RETURNED);
        assertThat(returned.returnedOn()).isEqualTo(TODAY);
    }

    @Test
    void loanStaysActiveIfBookServiceIsDown() {
        Loan loan = new Loan(1L, "Effective Java", "M-101", TODAY.minusDays(3), TODAY.plusDays(11));
        when(loanRepository.findById(7L)).thenReturn(Optional.of(loan));
        when(bookClient.returnCopy(1L)).thenThrow(new BookServiceUnavailableException(new RuntimeException("timeout")));

        assertThatThrownBy(() -> loanService.returnBook(7L)).isInstanceOf(BookServiceUnavailableException.class);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    void returningTwiceIsRejectedWithoutCallingBookService() {
        Loan loan = new Loan(1L, "Effective Java", "M-101", TODAY.minusDays(3), TODAY.plusDays(11));
        loan.markReturned(TODAY.minusDays(1));
        when(loanRepository.findById(7L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> loanService.returnBook(7L)).isInstanceOf(BusinessRuleException.class);
        verify(bookClient, never()).returnCopy(anyLong());
    }

    @Test
    void activeLoanPastItsDueDateIsOverdue() {
        Loan loan = new Loan(1L, "Effective Java", "M-101", TODAY.minusDays(20), TODAY.minusDays(6));
        when(loanRepository.findById(7L)).thenReturn(Optional.of(loan));

        assertThat(loanService.getById(7L).overdue()).isTrue();
    }
}

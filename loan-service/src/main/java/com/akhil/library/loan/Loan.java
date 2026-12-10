package com.akhil.library.loan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * A loan stores the book id and title as plain values. Books live in book-service's
 * database, so there is no foreign key or JPA relation across services.
 */
@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookId;

    @Column(nullable = false, length = 200)
    private String bookTitle;

    @Column(nullable = false, length = 40)
    private String memberId;

    @Column(nullable = false)
    private LocalDate borrowedOn;

    @Column(nullable = false)
    private LocalDate dueOn;

    private LocalDate returnedOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status;

    protected Loan() {
        // required by JPA
    }

    public Loan(Long bookId, String bookTitle, String memberId, LocalDate borrowedOn, LocalDate dueOn) {
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.memberId = memberId;
        this.borrowedOn = borrowedOn;
        this.dueOn = dueOn;
        this.status = LoanStatus.ACTIVE;
    }

    public void markReturned(LocalDate date) {
        this.returnedOn = date;
        this.status = LoanStatus.RETURNED;
    }

    public boolean isOverdue(LocalDate today) {
        return status == LoanStatus.ACTIVE && today.isAfter(dueOn);
    }

    public Long getId() {
        return id;
    }

    public Long getBookId() {
        return bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public String getMemberId() {
        return memberId;
    }

    public LocalDate getBorrowedOn() {
        return borrowedOn;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }

    public LocalDate getReturnedOn() {
        return returnedOn;
    }

    public LoanStatus getStatus() {
        return status;
    }
}

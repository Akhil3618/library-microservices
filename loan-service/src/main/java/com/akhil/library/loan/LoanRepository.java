package com.akhil.library.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    long countByMemberIdAndStatus(String memberId, LoanStatus status);

    boolean existsByMemberIdAndBookIdAndStatus(String memberId, Long bookId, LoanStatus status);

    List<Loan> findByMemberIdOrderByBorrowedOnDesc(String memberId);

    List<Loan> findAllByOrderByBorrowedOnDesc();
}

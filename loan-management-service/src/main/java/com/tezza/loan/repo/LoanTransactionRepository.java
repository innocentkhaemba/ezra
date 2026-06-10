package com.tezza.loan.repo;

import com.tezza.loan.domain.LoanTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanTransactionRepository extends JpaRepository<LoanTransaction, Long> {
    List<LoanTransaction> findByLoanIdOrderByCreatedAtAsc(Long loanId);
}

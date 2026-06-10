package com.tezza.loan.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_transaction")
@Getter
@Setter
@NoArgsConstructor
public class LoanTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(nullable = false)
    private String type; // DISBURSEMENT, PAYMENT

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "principal_portion", nullable = false)
    private BigDecimal principalPortion = BigDecimal.ZERO;

    @Column(name = "interest_portion", nullable = false)
    private BigDecimal interestPortion = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}

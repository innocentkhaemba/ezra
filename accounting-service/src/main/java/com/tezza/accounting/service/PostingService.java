package com.tezza.accounting.service;

import com.tezza.accounting.domain.Direction;
import com.tezza.accounting.domain.Journal;
import com.tezza.accounting.domain.PostingRule;
import com.tezza.accounting.repo.PostingRuleRepository;
import com.tezza.events.LoanDisbursed;
import com.tezza.events.PaymentReceived;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Owns the posting rules: maps a business event to a balanced journal.
 * Simple single-Dr/single-Cr events use the {@code posting_rule} config table;
 * payments are split across principal and interest income explicitly.
 */
@Service
@RequiredArgsConstructor
public class PostingService {

    static final String CASH = "1000";
    static final String LOAN_RECEIVABLE = "1100";
    static final String INTEREST_INCOME = "4000";

    private final PostingRuleRepository ruleRepo;
    private final AccountingService accounting;

    public void onDisbursement(LoanDisbursed e) {
        PostingRule rule = ruleRepo.findByEventType("LoanDisbursed")
                .orElseThrow(() -> new IllegalStateException("No posting rule for LoanDisbursed"));
        Journal j = new Journal();
        j.setReference("LoanDisbursed:" + e.loanId());
        j.setDescription("Loan disbursement for loan " + e.loanId());
        j.setSourceEvent(e.eventId());
        j.addEntry(rule.getDrCode(), Direction.DEBIT, e.amount());
        j.addEntry(rule.getCrCode(), Direction.CREDIT, e.amount());
        accounting.post(j);
    }

    public void onPayment(PaymentReceived e) {
        Journal j = new Journal();
        j.setReference("PaymentReceived:" + e.loanId());
        j.setDescription("Repayment for loan " + e.loanId());
        j.setSourceEvent(e.eventId());
        // Cash comes in...
        j.addEntry(CASH, Direction.DEBIT, e.amount());
        // ...and is allocated to outstanding principal and interest income
        if (nonZero(e.principalPortion())) {
            j.addEntry(LOAN_RECEIVABLE, Direction.CREDIT, e.principalPortion());
        }
        if (nonZero(e.interestPortion())) {
            j.addEntry(INTEREST_INCOME, Direction.CREDIT, e.interestPortion());
        }
        accounting.post(j);
    }

    private boolean nonZero(BigDecimal v) {
        return v != null && v.signum() > 0;
    }
}

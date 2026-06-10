package com.tezza.loan.service;

import com.tezza.events.*;
import com.tezza.loan.client.CustomerClient;
import com.tezza.loan.client.CustomerClient.CustomerView;
import com.tezza.loan.client.ProductClient;
import com.tezza.loan.client.ProductClient.ProductView;
import com.tezza.loan.domain.*;
import com.tezza.loan.messaging.EventPublisher;
import com.tezza.loan.repo.LoanRepository;
import com.tezza.loan.repo.LoanTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepo;
    private final LoanTransactionRepository txnRepo;
    private final ScheduleGenerator scheduleGenerator;
    private final CustomerClient customerClient;
    private final ProductClient productClient;
    private final EventPublisher events;

    public List<Loan> findAll() {
        return loanRepo.findAll();
    }

    public Loan findById(Long id) {
        return loanRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No loan " + id));
    }

    /**
     * Applies for a loan. Validates customer + product, then checks eligibility
     * against the customer's loan limit. If the requested principal is within the
     * limit the loan is booked and <b>disbursed immediately</b>; otherwise it is
     * recorded as DECLINED and a not-eligible notification is emitted.
     */
    @Transactional
    public Loan apply(Long customerId, Long productId, BigDecimal principal) {
        CustomerView customer = customerClient.getCustomer(customerId);
        if (!"ACTIVE".equals(customer.status())) {
            throw new IllegalArgumentException("Customer is not active");
        }
        ProductView product = productClient.getProduct(productId);
        if (!product.active()) {
            throw new IllegalArgumentException("Product is not active");
        }
        if (principal.compareTo(product.minAmount()) < 0 || principal.compareTo(product.maxAmount()) > 0) {
            throw new IllegalArgumentException("Principal outside product limits ["
                    + product.minAmount() + ", " + product.maxAmount() + "]");
        }

        Loan loan = new Loan();
        loan.setCustomerId(customerId);
        loan.setProductId(productId);
        loan.setMsisdn(customer.msisdn());
        loan.setPrincipal(principal);
        loan.setInterestRate(product.interestRate());
        loan.setTermMonths(product.termMonths());

        BigDecimal limit = customer.loanLimit() == null ? BigDecimal.ZERO : customer.loanLimit();
        if (principal.compareTo(limit) > 0) {
            return decline(loan, principal, limit);
        }
        return bookAndDisburse(loan, principal);
    }

    /** Eligible path: build the schedule and release funds straight away. */
    private Loan bookAndDisburse(Loan loan, BigDecimal principal) {
        scheduleGenerator.generate(loan, LocalDate.now().plusMonths(1));
        loan.setStatus(LoanStatus.DISBURSED);
        loan.setDisbursedAt(Instant.now());
        Loan saved = loanRepo.save(loan);
        recordTransaction(saved, "DISBURSEMENT", principal, principal, BigDecimal.ZERO);

        events.publish(Messaging.LOAN_BOOKED,
                new LoanBooked(newId(), Instant.now(), saved.getId(), saved.getCustomerId(),
                        saved.getMsisdn(), principal, saved.getCurrency()));
        events.publish(Messaging.LOAN_DISBURSED,
                new LoanDisbursed(newId(), Instant.now(), saved.getId(), saved.getCustomerId(),
                        saved.getMsisdn(), principal, saved.getCurrency()));
        return saved;
    }

    /** Not-eligible path: record the declined application and notify the customer. */
    private Loan decline(Loan loan, BigDecimal principal, BigDecimal limit) {
        loan.setStatus(LoanStatus.DECLINED);
        Loan saved = loanRepo.save(loan);
        String reason = "Requested " + principal + " exceeds loan limit " + limit;

        events.publish(Messaging.LOAN_DECLINED,
                new LoanDeclined(newId(), Instant.now(), saved.getId(), saved.getCustomerId(),
                        saved.getMsisdn(), principal, saved.getCurrency(), reason));
        return saved;
    }

    /**
     * Applies a repayment. Allocates to outstanding interest first, then principal.
     * Clears the loan when nothing remains outstanding.
     */
    @Transactional
    public Loan pay(Long loanId, BigDecimal amount) {
        Loan loan = findById(loanId);
        if (loan.getStatus() != LoanStatus.DISBURSED && loan.getStatus() != LoanStatus.REPAYING) {
            throw new IllegalStateException("Loan is not in a repayable state: " + loan.getStatus());
        }
        if (amount.compareTo(loan.totalOutstanding()) > 0) {
            throw new IllegalArgumentException("Payment exceeds outstanding balance "
                    + loan.totalOutstanding());
        }

        BigDecimal interestPortion = amount.min(loan.getOutstandingInterest());
        BigDecimal principalPortion = amount.subtract(interestPortion);
        loan.setOutstandingInterest(loan.getOutstandingInterest().subtract(interestPortion));
        loan.setOutstandingPrincipal(loan.getOutstandingPrincipal().subtract(principalPortion));
        loan.setStatus(LoanStatus.REPAYING);
        recordTransaction(loan, "PAYMENT", amount, principalPortion, interestPortion);
        markInstallmentsPaid(loan);

        events.publish(Messaging.PAYMENT_RECEIVED,
                new PaymentReceived(newId(), Instant.now(), loan.getId(), loan.getCustomerId(),
                        loan.getMsisdn(), amount, principalPortion, interestPortion, loan.getCurrency()));

        if (loan.totalOutstanding().signum() == 0) {
            loan.setStatus(LoanStatus.CLEARED);
            loan.setClearedAt(Instant.now());
            events.publish(Messaging.LOAN_CLEARED,
                    new LoanCleared(newId(), Instant.now(), loan.getId(),
                            loan.getCustomerId(), loan.getMsisdn()));
        }
        return loan;
    }

    private void recordTransaction(Loan loan, String type, BigDecimal amount,
                                   BigDecimal principalPortion, BigDecimal interestPortion) {
        LoanTransaction txn = new LoanTransaction();
        txn.setLoan(loan);
        txn.setType(type);
        txn.setAmount(amount);
        txn.setPrincipalPortion(principalPortion);
        txn.setInterestPortion(interestPortion);
        txnRepo.save(txn);
    }

    /** Marks the earliest installments paid up to the cumulative amount repaid. */
    private void markInstallmentsPaid(Loan loan) {
        BigDecimal cumulativePaid = txnRepo.findByLoanIdOrderByCreatedAtAsc(loan.getId()).stream()
                .filter(t -> "PAYMENT".equals(t.getType()))
                .map(LoanTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal running = BigDecimal.ZERO;
        for (RepaymentSchedule line : loan.getSchedule()) {
            running = running.add(line.getPrincipalDue()).add(line.getInterestDue());
            line.setPaid(running.compareTo(cumulativePaid) <= 0);
        }
    }

    private String newId() {
        return UUID.randomUUID().toString();
    }
}

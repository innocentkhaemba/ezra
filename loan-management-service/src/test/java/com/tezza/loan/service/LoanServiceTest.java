package com.tezza.loan.service;

import com.tezza.events.*;
import com.tezza.loan.client.CustomerClient;
import com.tezza.loan.client.CustomerClient.CustomerView;
import com.tezza.loan.client.ProductClient;
import com.tezza.loan.client.ProductClient.ProductView;
import com.tezza.loan.domain.Loan;
import com.tezza.loan.domain.LoanStatus;
import com.tezza.loan.repo.LoanRepository;
import com.tezza.loan.repo.LoanTransactionRepository;
import com.tezza.loan.messaging.EventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock LoanRepository loanRepo;
    @Mock LoanTransactionRepository txnRepo;
    @Mock CustomerClient customerClient;
    @Mock ProductClient productClient;
    @Mock EventPublisher events;

    LoanService service;

    @BeforeEach
    void setUp() {
        // Real ScheduleGenerator — it is pure logic with no collaborators.
        service = new LoanService(loanRepo, txnRepo, new ScheduleGenerator(),
                customerClient, productClient, events);
    }

    private CustomerView customer(String status, String limit) {
        return new CustomerView(1L, "Asha", "254700111222", new BigDecimal(limit), status);
    }

    private ProductView product(boolean active) {
        return new ProductView(1L, "PERSONAL-12", "Personal", new BigDecimal("0.18"),
                12, new BigDecimal("1000"), new BigDecimal("500000"), active);
    }

    private void stubSaveAssigningId(long id) {
        when(loanRepo.save(any(Loan.class))).thenAnswer(inv -> {
            Loan l = inv.getArgument(0);
            l.setId(id);
            return l;
        });
    }

    // ---- apply: eligibility branching -------------------------------------

    @Test
    void apply_eligible_disbursesImmediatelyAndPublishesBookedAndDisbursed() {
        when(customerClient.getCustomer(1L)).thenReturn(customer("ACTIVE", "20000"));
        when(productClient.getProduct(1L)).thenReturn(product(true));
        stubSaveAssigningId(10L);

        Loan loan = service.apply(1L, 1L, new BigDecimal("12000"));

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.DISBURSED);
        assertThat(loan.getDisbursedAt()).isNotNull();
        assertThat(loan.getSchedule()).hasSize(12);
        assertThat(loan.getOutstandingPrincipal()).isEqualByComparingTo("12000");
        assertThat(loan.getOutstandingInterest()).isEqualByComparingTo("2160"); // 12000*0.18

        verify(events).publish(eq(Messaging.LOAN_BOOKED), any(LoanBooked.class));
        verify(events).publish(eq(Messaging.LOAN_DISBURSED), any(LoanDisbursed.class));
        verify(txnRepo).save(any()); // disbursement transaction recorded
    }

    @Test
    void apply_overLimit_declinesAndPublishesDeclinedOnly() {
        when(customerClient.getCustomer(1L)).thenReturn(customer("ACTIVE", "5000"));
        when(productClient.getProduct(1L)).thenReturn(product(true));
        stubSaveAssigningId(11L);

        Loan loan = service.apply(1L, 1L, new BigDecimal("12000"));

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.DECLINED);
        assertThat(loan.getDisbursedAt()).isNull();
        assertThat(loan.getSchedule()).isEmpty();

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(events).publish(eq(Messaging.LOAN_DECLINED), event.capture());
        assertThat(event.getValue()).isInstanceOf(LoanDeclined.class);
        assertThat(((LoanDeclined) event.getValue()).reason()).contains("5000");

        verify(events, never()).publish(eq(Messaging.LOAN_DISBURSED), any());
        verify(events, never()).publish(eq(Messaging.LOAN_BOOKED), any());
    }

    @Test
    void apply_rejectsInactiveCustomer() {
        when(customerClient.getCustomer(1L)).thenReturn(customer("INACTIVE", "20000"));

        assertThatThrownBy(() -> service.apply(1L, 1L, new BigDecimal("12000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not active");

        verifyNoInteractions(events);
        verify(loanRepo, never()).save(any());
    }

    @Test
    void apply_rejectsInactiveProduct() {
        when(customerClient.getCustomer(1L)).thenReturn(customer("ACTIVE", "20000"));
        when(productClient.getProduct(1L)).thenReturn(product(false));

        assertThatThrownBy(() -> service.apply(1L, 1L, new BigDecimal("12000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product is not active");

        verifyNoInteractions(events);
    }

    @Test
    void apply_rejectsPrincipalOutsideProductLimits() {
        when(customerClient.getCustomer(1L)).thenReturn(customer("ACTIVE", "20000"));
        when(productClient.getProduct(1L)).thenReturn(product(true));

        assertThatThrownBy(() -> service.apply(1L, 1L, new BigDecimal("999999999")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("product limits");

        verifyNoInteractions(events);
    }

    // ---- pay: allocation + clearing ---------------------------------------

    /** A disbursed 12000 @ 18% / 12m loan: outstanding 12000 principal + 2160 interest. */
    private Loan disbursedLoan(long id) {
        Loan loan = new Loan();
        loan.setCustomerId(1L);
        loan.setProductId(1L);
        loan.setMsisdn("254700111222");
        loan.setPrincipal(new BigDecimal("12000"));
        loan.setInterestRate(new BigDecimal("0.18"));
        loan.setTermMonths(12);
        new ScheduleGenerator().generate(loan, LocalDate.now().plusMonths(1));
        loan.setStatus(LoanStatus.DISBURSED);
        loan.setId(id);
        return loan;
    }

    @Test
    void pay_partial_allocatesInterestFirstAndMovesToRepaying() {
        Loan loan = disbursedLoan(20L);
        when(loanRepo.findById(20L)).thenReturn(Optional.of(loan));
        when(txnRepo.findByLoanIdOrderByCreatedAtAsc(20L)).thenReturn(List.of());

        Loan result = service.pay(20L, new BigDecimal("5000"));

        assertThat(result.getStatus()).isEqualTo(LoanStatus.REPAYING);
        assertThat(result.getOutstandingInterest()).isEqualByComparingTo("0");      // 2160 cleared
        assertThat(result.getOutstandingPrincipal()).isEqualByComparingTo("9160");  // 12000 - 2840

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(events).publish(eq(Messaging.PAYMENT_RECEIVED), event.capture());
        PaymentReceived pr = (PaymentReceived) event.getValue();
        assertThat(pr.interestPortion()).isEqualByComparingTo("2160");
        assertThat(pr.principalPortion()).isEqualByComparingTo("2840");
        verify(events, never()).publish(eq(Messaging.LOAN_CLEARED), any());
    }

    @Test
    void pay_full_clearsLoanAndPublishesCleared() {
        Loan loan = disbursedLoan(21L);
        when(loanRepo.findById(21L)).thenReturn(Optional.of(loan));
        when(txnRepo.findByLoanIdOrderByCreatedAtAsc(21L)).thenReturn(List.of());

        Loan result = service.pay(21L, new BigDecimal("14160")); // 12000 + 2160

        assertThat(result.getStatus()).isEqualTo(LoanStatus.CLEARED);
        assertThat(result.getClearedAt()).isNotNull();
        assertThat(result.totalOutstanding()).isEqualByComparingTo("0");
        verify(events).publish(eq(Messaging.PAYMENT_RECEIVED), any());
        verify(events).publish(eq(Messaging.LOAN_CLEARED), any(LoanCleared.class));
    }

    @Test
    void pay_rejectsAmountExceedingOutstanding() {
        Loan loan = disbursedLoan(22L);
        when(loanRepo.findById(22L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> service.pay(22L, new BigDecimal("20000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds outstanding");

        verifyNoInteractions(events);
    }

    @Test
    void pay_rejectsLoanNotInRepayableState() {
        Loan declined = new Loan();
        declined.setId(23L);
        declined.setStatus(LoanStatus.DECLINED);
        when(loanRepo.findById(23L)).thenReturn(Optional.of(declined));

        assertThatThrownBy(() -> service.pay(23L, new BigDecimal("100")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not in a repayable state");
    }
}

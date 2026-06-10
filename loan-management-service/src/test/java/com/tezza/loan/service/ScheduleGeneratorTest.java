package com.tezza.loan.service;

import com.tezza.loan.domain.Loan;
import com.tezza.loan.domain.RepaymentSchedule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleGeneratorTest {

    private final ScheduleGenerator generator = new ScheduleGenerator();

    private Loan loan(String principal, String annualRate, int term) {
        Loan loan = new Loan();
        loan.setPrincipal(new BigDecimal(principal));
        loan.setInterestRate(new BigDecimal(annualRate));
        loan.setTermMonths(term);
        return loan;
    }

    @Test
    void generatesOneInstallmentPerMonthWithCorrectOutstanding() {
        Loan loan = loan("12000", "0.18", 12);

        generator.generate(loan, LocalDate.of(2026, 1, 1));

        assertThat(loan.getSchedule()).hasSize(12);
        // flat interest = 12000 * 0.18 * 12/12 = 2160
        assertThat(loan.getOutstandingPrincipal()).isEqualByComparingTo("12000");
        assertThat(loan.getOutstandingInterest()).isEqualByComparingTo("2160");

        RepaymentSchedule first = loan.getSchedule().get(0);
        assertThat(first.getInstallmentNumber()).isEqualTo(1);
        assertThat(first.getDueDate()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(first.getPrincipalDue()).isEqualByComparingTo("1000"); // 12000/12
        assertThat(first.getInterestDue()).isEqualByComparingTo("180"); // 2160/12
    }

    @Test
    void scheduleTotalsReconcileToPrincipalAndInterest() {
        Loan loan = loan("10000", "0.235", 7); // deliberately awkward -> rounding drift

        generator.generate(loan, LocalDate.of(2026, 1, 1));

        BigDecimal principalSum = loan.getSchedule().stream()
                .map(RepaymentSchedule::getPrincipalDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestSum = loan.getSchedule().stream()
                .map(RepaymentSchedule::getInterestDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // The final installment absorbs rounding, so sums must reconcile exactly.
        assertThat(principalSum).isEqualByComparingTo(loan.getOutstandingPrincipal());
        assertThat(interestSum).isEqualByComparingTo(loan.getOutstandingInterest());
        assertThat(principalSum).isEqualByComparingTo("10000");
    }

    @Test
    void dueDatesAreConsecutiveMonths() {
        Loan loan = loan("6000", "0.12", 3);

        generator.generate(loan, LocalDate.of(2026, 1, 15));

        assertThat(loan.getSchedule()).extracting(RepaymentSchedule::getDueDate)
                .containsExactly(
                        LocalDate.of(2026, 1, 15),
                        LocalDate.of(2026, 2, 15),
                        LocalDate.of(2026, 3, 15));
    }
}

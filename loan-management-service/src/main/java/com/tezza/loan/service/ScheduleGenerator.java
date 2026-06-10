package com.tezza.loan.service;

import com.tezza.loan.domain.Loan;
import com.tezza.loan.domain.RepaymentSchedule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Builds a flat-interest repayment schedule:
 *   totalInterest = principal * annualRate * termMonths / 12
 * spread evenly across equal monthly installments. The final installment
 * absorbs any rounding remainder so the totals reconcile exactly.
 */
@Component
public class ScheduleGenerator {

    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    public void generate(Loan loan, LocalDate firstDueDate) {
        int term = loan.getTermMonths();
        BigDecimal principal = loan.getPrincipal();

        BigDecimal totalInterest = principal
                .multiply(loan.getInterestRate())
                .multiply(BigDecimal.valueOf(term))
                .divide(MONTHS_PER_YEAR, 2, RoundingMode.HALF_UP);

        BigDecimal principalPer = principal.divide(BigDecimal.valueOf(term), 2, RoundingMode.HALF_UP);
        BigDecimal interestPer = totalInterest.divide(BigDecimal.valueOf(term), 2, RoundingMode.HALF_UP);

        BigDecimal principalAccum = BigDecimal.ZERO;
        BigDecimal interestAccum = BigDecimal.ZERO;

        for (int i = 1; i <= term; i++) {
            BigDecimal principalDue = principalPer;
            BigDecimal interestDue = interestPer;
            if (i == term) { // last installment soaks up rounding drift
                principalDue = principal.subtract(principalAccum);
                interestDue = totalInterest.subtract(interestAccum);
            }
            principalAccum = principalAccum.add(principalDue);
            interestAccum = interestAccum.add(interestDue);

            RepaymentSchedule rs = new RepaymentSchedule();
            rs.setLoan(loan);
            rs.setInstallmentNumber(i);
            rs.setDueDate(firstDueDate.plusMonths(i - 1L));
            rs.setPrincipalDue(principalDue);
            rs.setInterestDue(interestDue);
            loan.getSchedule().add(rs);
        }

        loan.setOutstandingPrincipal(principal);
        loan.setOutstandingInterest(totalInterest);
    }
}

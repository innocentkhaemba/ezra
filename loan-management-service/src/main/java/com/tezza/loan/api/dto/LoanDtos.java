package com.tezza.loan.api.dto;

import com.tezza.loan.domain.LoanStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class LoanDtos {

    public record BookRequest(
            @NotNull Long customerId,
            @NotNull Long productId,
            @NotNull @Positive BigDecimal principal
    ) {}

    public record PaymentRequest(
            @NotNull @Positive BigDecimal amount
    ) {}

    public record ScheduleLine(
            Integer installmentNumber,
            LocalDate dueDate,
            BigDecimal principalDue,
            BigDecimal interestDue,
            boolean paid
    ) {}

    public record Response(
            Long id,
            Long customerId,
            Long productId,
            String msisdn,
            BigDecimal principal,
            BigDecimal interestRate,
            Integer termMonths,
            String currency,
            LoanStatus status,
            BigDecimal outstandingPrincipal,
            BigDecimal outstandingInterest,
            List<ScheduleLine> schedule
    ) {}
}

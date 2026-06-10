package com.tezza.product.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public class ProductDtos {

    public record FeeRequest(
            @NotBlank String name,
            @NotBlank String feeType,
            @NotNull @PositiveOrZero BigDecimal value
    ) {}

    public record CreateRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotNull @Positive BigDecimal interestRate,
            @NotNull @Positive Integer termMonths,
            @NotNull @Positive BigDecimal minAmount,
            @NotNull @Positive BigDecimal maxAmount,
            String repaymentFrequency,
            @Valid List<FeeRequest> fees
    ) {}

    public record FeeResponse(Long id, String name, String feeType, BigDecimal value) {}

    public record Response(
            Long id,
            String code,
            String name,
            BigDecimal interestRate,
            Integer termMonths,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String repaymentFrequency,
            boolean active,
            List<FeeResponse> fees
    ) {}
}

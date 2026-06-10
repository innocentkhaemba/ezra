package com.tezza.customer.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public class CustomerDtos {

    public record CreateRequest(
            @NotBlank String fullName,
            @NotBlank String msisdn,
            @Email String email,
            @NotBlank String nationalId,
            @NotNull @PositiveOrZero BigDecimal loanLimit
    ) {}

    public record UpdateRequest(
            @NotBlank String fullName,
            @Email String email,
            @NotNull @PositiveOrZero BigDecimal loanLimit,
            @NotBlank String status
    ) {}

    public record Response(
            Long id,
            String fullName,
            String msisdn,
            String email,
            String nationalId,
            BigDecimal loanLimit,
            String status
    ) {}
}

package com.tezza.accounting.api.dto;

import com.tezza.accounting.domain.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class GlAccountDtos {

    public record CreateRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotNull AccountType type
    ) {}

    public record Response(
            Long id,
            String code,
            String name,
            AccountType type,
            BigDecimal balance
    ) {}
}

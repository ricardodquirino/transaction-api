package com.payments.web.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TransactionCreateRequest(
        @NotNull String account_document_number,
        @NotNull String operation_code,
        @NotNull BigDecimal amount
) {}

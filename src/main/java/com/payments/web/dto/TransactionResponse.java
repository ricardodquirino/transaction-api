package com.payments.web.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransactionResponse(
        String account_document_number,
        String operation_code,
        String operation_description,
        BigDecimal amount,
        BigDecimal balance,
        OffsetDateTime event_date
) {}
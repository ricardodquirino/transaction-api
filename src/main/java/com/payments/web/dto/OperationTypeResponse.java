package com.payments.web.dto;

import com.payments.domain.OperationType;
import lombok.Builder;

@Builder
public record OperationTypeResponse(
        String description,
        String operationCode
) {
    public static OperationTypeResponse fromEntity(OperationType entity) {
        return OperationTypeResponse.builder()
                .description(entity.getDescription())
                .operationCode(entity.getOperationCode())
                .build();
    }
}
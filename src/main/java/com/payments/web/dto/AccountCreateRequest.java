package com.payments.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountCreateRequest(@NotBlank @Size(min = 11, max = 20) String document_number) {
}

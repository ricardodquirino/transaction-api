package com.payments.web.error;


public enum ErrorMessage {

    ACCOUNT_NOT_FOUND("Account not found for document number: %s"),
    ACCOUNT_ALREADY_EXISTS("Account already exists for document number: %s"),
    OPERATION_TYPE_NOT_FOUND("Operation type not found for code: %s"),
    OPERATION_TYPE_UNSUPPORTED("Unsupported operation code: %s"),
    TRANSACTION_AMOUNT_ZERO("Transaction amount cannot be zero"),
    VALIDATION_ERROR("Validation error"),
    INVALID_PARAMETER_TYPE("Invalid parameter type"),
    ENDPOINT_NOT_FOUND("Endpoint not found");

    private final String message;

    ErrorMessage(String message) {
        this.message = message;
    }

    public String format(Object... args) {
        return String.format(message, args);
    }

    public String getMessage() {
        return message;
    }
}
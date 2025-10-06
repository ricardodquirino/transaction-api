package com.payments.web.error;

public class AccountAlreadyExistsException extends RuntimeException {
    public AccountAlreadyExistsException(String documentNumber) {
        super(ErrorMessage.ACCOUNT_ALREADY_EXISTS.format(documentNumber));
    }
}
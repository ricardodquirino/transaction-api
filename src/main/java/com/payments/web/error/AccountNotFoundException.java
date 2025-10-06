package com.payments.web.error;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(String documentNumber) {
        super(ErrorMessage.ACCOUNT_NOT_FOUND.format(documentNumber));
    }
}

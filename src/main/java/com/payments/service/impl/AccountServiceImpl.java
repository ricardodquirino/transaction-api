package com.payments.service.impl;

import com.payments.domain.Account;
import com.payments.service.AccountService;
import com.payments.repository.AccountRepository;
import com.payments.web.error.AccountAlreadyExistsException;
import com.payments.web.error.AccountNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {
    private final AccountRepository accountRepository;

    public Account create(String documentNumber) {
        if (accountRepository.existsByDocumentNumber(documentNumber)) {
            throw new AccountAlreadyExistsException(documentNumber);
        }

        var account = Account.builder()
                .documentNumber(documentNumber)
                .build();

        return accountRepository.save(account);
    }
    public Account findByDocumentNumber(String documentNumber) {
        return accountRepository.findByDocumentNumber(documentNumber).orElseThrow(() -> new AccountNotFoundException(documentNumber));
    }

}

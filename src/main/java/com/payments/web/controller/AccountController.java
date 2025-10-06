package com.payments.web.controller;

import com.payments.domain.Account;
import com.payments.service.AccountService;
import com.payments.web.dto.AccountCreateRequest;
import com.payments.web.dto.AccountResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody AccountCreateRequest req) {
        Account account = accountService.create(req.document_number());
        return new AccountResponse(account.getDocumentNumber());
    }

    @GetMapping("/{documentNumber}")
    public AccountResponse get(@PathVariable("documentNumber") String documentNumber) {
        Account account = accountService.findByDocumentNumber(documentNumber);
        return new AccountResponse(account.getDocumentNumber());
    }
}

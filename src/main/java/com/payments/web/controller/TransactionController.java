package com.payments.web.controller;

import com.payments.domain.Transaction;
import com.payments.service.TransactionService;
import com.payments.web.dto.TransactionCreateRequest;
import com.payments.web.dto.TransactionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@Valid @RequestBody TransactionCreateRequest req) {
        Transaction transaction = service.create(req.account_document_number(), req.operation_code(), req.amount());
        return new TransactionResponse(
                transaction.getAccount().getDocumentNumber(),
                transaction.getOperationType().getOperationCode(),
                transaction.getOperationType().getDescription(),
                transaction.getAmount(),
                transaction.getBalance(),
                transaction.getEventDate()
        );
    }

    @GetMapping("/{accountDocumentNumber}")
    public List<TransactionResponse> listByAccountDocumentNumber(@RequestParam(name = "AccountDocumentNumber") String accountDocumentNumber) {
        return service.findByAccountDocumentNumber(accountDocumentNumber).stream()
                .map(transaction -> new TransactionResponse(
                        transaction.getAccount().getDocumentNumber(),
                        transaction.getOperationType().getOperationCode(),
                        transaction.getOperationType().getDescription(),
                        transaction.getAmount(),
                        transaction.getBalance(),
                        transaction.getEventDate()
                ))
                .toList();
    }
}

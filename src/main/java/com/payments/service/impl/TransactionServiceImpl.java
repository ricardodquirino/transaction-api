package com.payments.service.impl;

import com.payments.domain.Account;
import com.payments.domain.OperationType;
import com.payments.domain.Transaction;
import com.payments.service.TransactionService;
import com.payments.repository.AccountRepository;
import com.payments.repository.OperationTypeRepository;
import com.payments.repository.TransactionRepository;
import com.payments.web.error.AccountNotFoundException;
import com.payments.web.error.ErrorMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final OperationTypeRepository operationTypeRepository;

    public Transaction create(String accountDocumentNumber, String operationCode, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException(String.valueOf(ErrorMessage.TRANSACTION_AMOUNT_ZERO));

        }

        Account account = accountRepository.findByDocumentNumber(accountDocumentNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountDocumentNumber));

        OperationType operationType = operationTypeRepository.findByOperationCode(operationCode)
                .orElseThrow(() -> new IllegalArgumentException(ErrorMessage.OPERATION_TYPE_NOT_FOUND.getMessage().formatted(operationCode)));

        BigDecimal signed = switch (operationCode) {
            case "01", "02", "03" -> amount.abs().negate();
            case "04" -> amount.abs();
            default -> throw new IllegalArgumentException(ErrorMessage.OPERATION_TYPE_UNSUPPORTED.format(operationCode));
        };

        var transaction = Transaction.builder()
                .account(account)
                .operationType(operationType)
                .amount(signed)
                .eventDate(OffsetDateTime.now())
                .build();

        return transactionRepository.save(transaction);
    }

    public java.util.List<Transaction> findByAccountDocumentNumber(String accountDocumentNumber) {
        if (!accountRepository.existsByDocumentNumber(accountDocumentNumber)) {
            throw new AccountNotFoundException(accountDocumentNumber);
        }
        return transactionRepository.findByAccount_DocumentNumberOrderByEventDateDesc(accountDocumentNumber);
    }
}

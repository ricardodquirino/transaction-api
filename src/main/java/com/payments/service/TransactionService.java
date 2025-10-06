package com.payments.service;


import com.payments.domain.Transaction;

import java.math.BigDecimal;


public interface TransactionService {
    Transaction create(String accountDocumentNumber, String operationCode, BigDecimal amount) ;
    java.util.List<Transaction> findByAccountDocumentNumber(String accountDocumentNumber) ;
}

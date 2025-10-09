package com.payments.repository;

import com.payments.domain.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccount_DocumentNumberOrderByEventDateDesc(String documentNumber);

    List<Transaction> findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
            Long accountId, List<String> operationCodes, BigDecimal zero
    );

}

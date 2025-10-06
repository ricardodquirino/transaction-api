package com.payments.repository;

import com.payments.domain.OperationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OperationTypeRepository extends JpaRepository<OperationType, Integer> {

    Optional<OperationType> findByOperationCode(String operationCode);
}

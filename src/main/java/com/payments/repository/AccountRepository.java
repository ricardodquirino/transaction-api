package com.payments.repository;


import com.payments.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByDocumentNumber(String documentNumber);

    boolean existsByDocumentNumber(String documentNumber);
}

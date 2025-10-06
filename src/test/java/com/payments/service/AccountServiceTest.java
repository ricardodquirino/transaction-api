package com.payments.service;

import com.payments.domain.Account;
import com.payments.repository.AccountRepository;
import com.payments.web.error.AccountAlreadyExistsException;
import com.payments.web.error.AccountNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.payments.service.impl.AccountServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountServiceImpl accountService;

    @Test
    void create_shouldSaveAndReturnAccount_whenDocumentNumberNotExists() {
        String document = "12345678900";

        when(accountRepository.existsByDocumentNumber(document)).thenReturn(false);

        Account toSave = Account.builder().documentNumber(document).build();
        Account saved = Account.builder().documentNumber(document).build();
        when(accountRepository.save(any(Account.class))).thenReturn(saved);

        var result = accountService.create(document);

        assertNotNull(result);
        assertEquals(document, result.getDocumentNumber());
        verify(accountRepository).existsByDocumentNumber(document);
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void create_shouldThrowAccountAlreadyExistsException_whenDocumentAlreadyExists() {
        String document = "12345678900";

        when(accountRepository.existsByDocumentNumber(document)).thenReturn(true);

        assertThrows(AccountAlreadyExistsException.class, () -> accountService.create(document));

        verify(accountRepository).existsByDocumentNumber(document);
        verify(accountRepository, never()).save(any());
    }

    @Test
    void findByDocumentNumber_shouldReturnAccount_whenExists() {
        String document = "12345678900";
        Account found = Account.builder().documentNumber(document).build();

        when(accountRepository.findByDocumentNumber(document)).thenReturn(Optional.of(found));

        var result = accountService.findByDocumentNumber(document);

        assertNotNull(result);
        assertEquals(document, result.getDocumentNumber());
        verify(accountRepository).findByDocumentNumber(document);
    }

    @Test
    void findByDocumentNumber_shouldThrowAccountNotFoundException_whenNotFound() {
        String document = "00000000000";

        when(accountRepository.findByDocumentNumber(document)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> accountService.findByDocumentNumber(document));

        verify(accountRepository).findByDocumentNumber(document);
    }
}
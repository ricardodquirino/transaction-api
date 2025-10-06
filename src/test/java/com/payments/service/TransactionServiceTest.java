package com.payments.service;

import com.payments.domain.Account;
import com.payments.domain.OperationType;
import com.payments.domain.Transaction;
import com.payments.repository.AccountRepository;
import com.payments.repository.OperationTypeRepository;
import com.payments.repository.TransactionRepository;
import com.payments.web.error.AccountNotFoundException;
import com.payments.web.error.ErrorMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.payments.service.impl.TransactionServiceImpl;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    TransactionRepository transactionRepository;

    @Mock
    AccountRepository accountRepository;

    @Mock
    OperationTypeRepository operationTypeRepository;

    @InjectMocks
    TransactionServiceImpl service;

    private Account account;

    @BeforeEach
    void setup() {
        account = Account.builder()
                .id(1L)
                .documentNumber("12345678900")
                .build();

        lenient().when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }


    @Test
    void create_shouldThrowIllegalArgument_whenAmountIsNull() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.create("12345678900", "01", null));
        assertEquals(String.valueOf(ErrorMessage.TRANSACTION_AMOUNT_ZERO), ex.getMessage());
    }

    @Test
    void create_shouldThrowIllegalArgument_whenAmountIsZero() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.create("12345678900", "01", BigDecimal.ZERO));
        assertEquals(String.valueOf(ErrorMessage.TRANSACTION_AMOUNT_ZERO), ex.getMessage());
    }

    @Test
    void create_shouldThrowAccountNotFound_whenAccountDoesNotExist() {
        when(accountRepository.findByDocumentNumber("404")).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class,
                () -> service.create("404", "01", new BigDecimal("10.00")));
    }

    @Test
    void create_shouldThrowIllegalArgument_whenOperationTypeNotFound() {
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(account));
        when(operationTypeRepository.findByOperationCode("01")).thenReturn(Optional.empty());

        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.create("12345678900", "01", new BigDecimal("10.00")));

        assertEquals(ErrorMessage.OPERATION_TYPE_NOT_FOUND.getMessage().formatted("01"), ex.getMessage());
    }

    @Test
    void create_shouldMakeAmountNegative_forCodes01_02_03() {
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(account));
        when(operationTypeRepository.findByOperationCode("01"))
                .thenReturn(Optional.of(OperationType.builder().id(1).description("Normal Purchase").operationCode("01").build()));

        var tx = service.create("12345678900", "01", new BigDecimal("100.00"));

        assertEquals(new BigDecimal("-100.00"), tx.getAmount());
        assertEquals("01", tx.getOperationType().getOperationCode());
        assertEquals(account, tx.getAccount());
    }

    @Test
    void create_shouldMakeAmountPositive_forCode04() {
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(account));
        when(operationTypeRepository.findByOperationCode("04"))
                .thenReturn(Optional.of(OperationType.builder().id(4).description("Credit Voucher").operationCode("04").build()));

        var tx = service.create("12345678900", "04", new BigDecimal("55.55"));

        assertEquals(new BigDecimal("55.55"), tx.getAmount());
        assertEquals("04", tx.getOperationType().getOperationCode());
    }

    @Test
    void create_shouldThrowIllegalArgument_whenUnsupportedOperationCode() {
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(account));
        when(operationTypeRepository.findByOperationCode("99"))
                .thenReturn(Optional.of(OperationType.builder().id(99).description("Unknown").operationCode("99").build()));

        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.create("12345678900", "99", new BigDecimal("10.00")));

        assertEquals(ErrorMessage.OPERATION_TYPE_UNSUPPORTED.format("99"), ex.getMessage());
    }

    @Test
    void create_shouldPersistTransaction_withAllFieldsFilled() {
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(account));
        when(operationTypeRepository.findByOperationCode("01"))
                .thenReturn(Optional.of(OperationType.builder().id(1).description("Normal Purchase").operationCode("01").build()));

        var result = service.create("12345678900", "01", new BigDecimal("7.00"));

        ArgumentCaptor<Transaction> cap = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(cap.capture());
        var saved = cap.getValue();

        assertNotNull(saved.getEventDate());
        assertTrue(saved.getEventDate().isBefore(OffsetDateTime.now().plusSeconds(5)));
        assertEquals(account, saved.getAccount());
        assertEquals("01", saved.getOperationType().getOperationCode());
        assertEquals(new BigDecimal("-7.00"), saved.getAmount());

        assertEquals(saved, result);
    }


    @Test
    void findByAccountDocumentNumber_shouldThrow404_whenAccountDoesNotExist() {
        when(accountRepository.existsByDocumentNumber("nope")).thenReturn(false);

        assertThrows(AccountNotFoundException.class,
                () -> service.findByAccountDocumentNumber("nope"));
        verify(transactionRepository, never()).findByAccount_DocumentNumberOrderByEventDateDesc(anyString());
    }

    @Test
    void findByAccountDocumentNumber_shouldReturnList_whenAccountExists() {
        when(accountRepository.existsByDocumentNumber("12345678900")).thenReturn(true);

        var op = OperationType.builder().id(1).description("Normal Purchase").operationCode("01").build();
        var t1 = Transaction.builder().id(10L).account(account).operationType(op)
                .amount(new BigDecimal("-10.00")).eventDate(OffsetDateTime.now()).build();
        var t2 = Transaction.builder().id(11L).account(account).operationType(op)
                .amount(new BigDecimal("-20.00")).eventDate(OffsetDateTime.now().minusDays(1)).build();

        when(transactionRepository.findByAccount_DocumentNumberOrderByEventDateDesc("12345678900"))
                .thenReturn(List.of(t1, t2));

        var list = service.findByAccountDocumentNumber("12345678900");

        assertEquals(2, list.size());
        assertEquals(10L, list.get(0).getId());
        assertEquals("01", list.get(0).getOperationType().getOperationCode());
    }
}
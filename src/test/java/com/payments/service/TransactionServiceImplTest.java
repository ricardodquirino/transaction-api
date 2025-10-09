/**
 * Tests for the business rule implemented in TransactionServiceImpl.calculateBalance(...)
 *
 * O método calculateBalance aplica o saldo positivo de uma transação de pagamento (operationCode = "04")
 * sobre dívidas (transações com operationCode "01","02","03" e balance < 0) da mesma conta, em ordem
 * decrescente por eventDate, iterando até:
 *  - o payment.balance ser zero (consumido) OU
 *  - todas as dívidas terem sido processadas.
 *
 * Resultado esperado (resumo):
 *  - Para criação: débitos (01/02/03) iniciam com amount == balance (negativo); crédito (04) inicia com amount == balance (positivo).
 *  - Ao processar um pagamento:
 *      * se pagamento == soma(dívidas) -> todas dívidas = 0 e payment.balance = 0
 *      * se pagamento < primeira dívida -> reduz somente a primeira dívida e payment.balance = 0
 *      * se pagamento > soma(dívidas) -> todas dívidas = 0 e payment.balance = sobra positiva
 *  - Dívidas com balance >= 0 são ignoradas.
 *  - Pagamentos inválidos (null, sem conta, balance <= 0) não devem gerar saves.
 */

package com.payments.service;

import com.payments.domain.Account;
import com.payments.domain.OperationType;
import com.payments.domain.Transaction;
import com.payments.repository.AccountRepository;
import com.payments.repository.OperationTypeRepository;
import com.payments.repository.TransactionRepository;
import com.payments.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private OperationTypeRepository operationTypeRepository;

    @InjectMocks
    private TransactionServiceImpl transactionServiceImpl;

    private Account accountUnderTest;

    @BeforeEach
    void setUp() {

        accountUnderTest = Account.builder().id(10L).documentNumber("12345678900").build();

        lenient().when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));
    }


    // Cria um OperationType com base no código, id e descrição
    private OperationType buildOperationType(String operationCode, int id, String description) {
        return OperationType.builder()
                .id(id)
                .operationCode(operationCode)
                .description(description)
                .build();
    }

    // Cria uma transação de DÍVIDA (01/02/03), garantindo regra de criação amount == balance (ambos negativos)
    private Transaction buildDebtTransaction(long id, String operationCode, String absoluteValue, OffsetDateTime eventDate) {
        BigDecimal negativeValue = new BigDecimal("-" + absoluteValue);
        return Transaction.builder()
                .id(id)
                .account(accountUnderTest)
                .operationType(buildOperationType(operationCode, Integer.parseInt(operationCode), "DEBIT"))
                .amount(negativeValue)
                .balance(negativeValue)
                .eventDate(eventDate)
                .build();
    }

    // Cria uma transação de PAGAMENTO/CRÉDITO (04), garantindo regra de criação amount == balance (positivo)
    private Transaction buildPaymentTransaction(long id, String value, OffsetDateTime eventDate) {
        BigDecimal positiveValue = new BigDecimal(value);
        return Transaction.builder()
                .id(id)
                .account(accountUnderTest)
                .operationType(buildOperationType("04", 4, "CREDIT"))
                .amount(positiveValue)
                .balance(positiveValue)
                .eventDate(eventDate)
                .build();
    }

    // Stub auxiliar para reduzir verbosidade ao simular busca de OperationType por código
    private void stubFindByOperationTypeCode(String operationCode, int id, String description) {
        when(operationTypeRepository.findByOperationCode(operationCode))
                .thenReturn(Optional.of(buildOperationType(operationCode, id, description)));
    }

    // --------------------------------------------------------------------------------------------
    // Testes das regras de criação
    // --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Criação: 01/02/03 iniciam amount == balance (negativo) e 04 inicia amount == balance (positivo)")
    void creationRules_amountEqualsBalance() {
        // Configura repositórios
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        stubFindByOperationTypeCode("01", 1, "Normal Purchase");
        stubFindByOperationTypeCode("02", 2, "Purchase with installments");
        stubFindByOperationTypeCode("03", 3, "Withdrawal");
        stubFindByOperationTypeCode("04", 4, "Credit Voucher");

        // // Cria débitos (01, 02, 03) e valida a regra de criação
        Transaction debitTransaction01 = transactionServiceImpl.create("12345678900", "01", new BigDecimal("100.00"));
        assertEquals(new BigDecimal("-100.00"), debitTransaction01.getAmount());
        assertEquals(debitTransaction01.getAmount(), debitTransaction01.getBalance());

        Transaction debitTransaction02 = transactionServiceImpl.create("12345678900", "02", new BigDecimal("50.00"));
        assertEquals(new BigDecimal("-50.00"), debitTransaction02.getAmount());
        assertEquals(debitTransaction02.getAmount(), debitTransaction02.getBalance());

        Transaction debitTransaction03 = transactionServiceImpl.create("12345678900", "03", new BigDecimal("30.00"));
        assertEquals(new BigDecimal("-30.00"), debitTransaction03.getAmount());
        assertEquals(debitTransaction03.getAmount(), debitTransaction03.getBalance());

        // // Cria crédito (04) sem dívidas simuladas (apenas valida a criação)
        when(transactionRepository.findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
                anyLong(), anyList(), any())
        ).thenReturn(List.of());

        Transaction paymentTransaction = transactionServiceImpl.create("12345678900", "04", new BigDecimal("200.00"));
        assertEquals(new BigDecimal("200.00"), paymentTransaction.getAmount());
        assertEquals(paymentTransaction.getAmount(), paymentTransaction.getBalance());
    }

    // --------------------------------------------------------------------------------------------
    // Testes do cálculo de abatimento (calculateBalance)
    // --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Pagamento igual à soma das dívidas → todas as dívidas zeram e pagamento zera")
    void paymentEqualsAllDebts_everythingZero() {
        // // Arrange
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        stubFindByOperationTypeCode("04", 4, "Credit Voucher");

        Transaction mostRecentDebtTransaction = buildDebtTransaction(1L, "01", "70.00", OffsetDateTime.now());
        Transaction olderDebtTransaction = buildDebtTransaction(2L, "02", "30.00", OffsetDateTime.now().minusHours(1));

        when(transactionRepository.findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
                eq(10L), anyList(), eq(BigDecimal.ZERO))
        ).thenReturn(List.of(mostRecentDebtTransaction, olderDebtTransaction)); // ordem DESC (mais recente primeiro)

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        // // Act: cria pagamento que invoca calculateBalance internamente
        Transaction paymentTransaction = transactionServiceImpl.create("12345678900", "04", new BigDecimal("100.00"));

        // // Assert
        assertEquals(BigDecimal.ZERO, mostRecentDebtTransaction.getBalance());
        assertEquals(BigDecimal.ZERO, olderDebtTransaction.getBalance());
        assertEquals(BigDecimal.ZERO, paymentTransaction.getBalance());

        verify(transactionRepository, times(1)).save(mostRecentDebtTransaction);
        verify(transactionRepository, times(1)).save(olderDebtTransaction);
        // Em geral, create salva o pagamento e calculateBalance salva novamente ao final
        verify(transactionRepository, times(2)).save(paymentTransaction);
    }

    @Test
    @DisplayName("Pagamento menor que a primeira dívida → reduz só a mais recente e pagamento zera")
    void paymentLessThanFirstDebt_reduceOnlyFirst() {
        // // Arrange
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        stubFindByOperationTypeCode("04", 4, "Credit Voucher");

        Transaction mostRecentDebtTransaction = buildDebtTransaction(1L, "03", "100.00", OffsetDateTime.now());             // -100
        Transaction olderDebtTransaction = buildDebtTransaction(2L, "01", "50.00", OffsetDateTime.now().minusHours(1));     // -50

        when(transactionRepository.findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
                eq(10L), anyList(), eq(BigDecimal.ZERO))
        ).thenReturn(List.of(mostRecentDebtTransaction, olderDebtTransaction));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        // // Act
        Transaction paymentTransaction = transactionServiceImpl.create("12345678900", "04", new BigDecimal("40.00"));       // +40

        // // Assert
        assertEquals(new BigDecimal("-60.00"), mostRecentDebtTransaction.getBalance()); // -100 + 40 = -60
        assertEquals(new BigDecimal("-50.00"), olderDebtTransaction.getBalance());      // não alterada
        assertEquals(BigDecimal.ZERO, paymentTransaction.getBalance());                 // pagamento consumido

        verify(transactionRepository, times(1)).save(mostRecentDebtTransaction);
        verify(transactionRepository, never()).save(olderDebtTransaction);
        verify(transactionRepository, times(2)).save(paymentTransaction);
    }

    @Test
    @DisplayName("Pagamento maior que todas as dívidas → todas zeram e sobra no pagamento")
    void paymentGreaterThanDebts_remainderOnPayment() {
        // // Arrange
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        stubFindByOperationTypeCode("04", 4, "Credit Voucher");

        Transaction mostRecentDebtTransaction = buildDebtTransaction(1L, "01", "30.00", OffsetDateTime.now());              // -30
        Transaction olderDebtTransaction = buildDebtTransaction(2L, "02", "20.00", OffsetDateTime.now().minusHours(1));     // -20

        when(transactionRepository.findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
                eq(10L), anyList(), eq(BigDecimal.ZERO))
        ).thenReturn(List.of(mostRecentDebtTransaction, olderDebtTransaction));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        // // Act
        Transaction paymentTransaction = transactionServiceImpl.create("12345678900", "04", new BigDecimal("80.00"));       // +80

        // // Assert
        assertEquals(BigDecimal.ZERO, mostRecentDebtTransaction.getBalance());
        assertEquals(BigDecimal.ZERO, olderDebtTransaction.getBalance());
        assertEquals(new BigDecimal("30.00"), paymentTransaction.getBalance()); // 80 - 50 = 30

        verify(transactionRepository, times(1)).save(mostRecentDebtTransaction);
        verify(transactionRepository, times(1)).save(olderDebtTransaction);
        verify(transactionRepository, times(2)).save(paymentTransaction);
    }

    @Test
    @DisplayName("Robustez: ignorar dívidas com balance >= 0 (repo já filtra)")
    void ignoresNonNegativeDebts() {
        // // Arrange
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        stubFindByOperationTypeCode("04", 4, "Credit Voucher");

        Transaction negativeDebtTransaction = buildDebtTransaction(1L, "02", "40.00", OffsetDateTime.now()); // -40

        when(transactionRepository.findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
                eq(10L), anyList(), eq(BigDecimal.ZERO))
        ).thenReturn(List.of(negativeDebtTransaction));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));


        Transaction paymentTransaction = transactionServiceImpl.create("12345678900", "04", new BigDecimal("30.00"));


        assertEquals(new BigDecimal("-10.00"), negativeDebtTransaction.getBalance());
        assertEquals(BigDecimal.ZERO, paymentTransaction.getBalance());

        verify(transactionRepository, times(1)).save(negativeDebtTransaction);
        verify(transactionRepository, times(2)).save(paymentTransaction);
    }

    @Test
    @DisplayName("Pagamento inválido (amount == 0) → create lança exceção e não há saves")
    void invalidPayment_earlyReturn() {
        // // Arrange: stubs não utilizados porque create valida antes de consultar
        lenient().when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        lenient().when(operationTypeRepository.findByOperationCode("04")).thenReturn(Optional.of(buildOperationType("04", 4, "Credit Voucher")));


        assertThrows(IllegalArgumentException.class, () -> transactionServiceImpl.create("12345678900", "04", BigDecimal.ZERO));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criação de débito (op=01) → calculateBalance não deve ser chamado e não há abatimento")
    void debitCreation_doesNotCalculateBalance() {
        // // Arrange
        when(accountRepository.findByDocumentNumber("12345678900")).thenReturn(Optional.of(accountUnderTest));
        stubFindByOperationTypeCode("01", 1, "Normal Purchase");

        // // Act
        Transaction createdDebitTransaction = transactionServiceImpl.create("12345678900", "01", new BigDecimal("50.00"));

        // // Assert: débito criado com amount == balance (negativos) e sem invocar cálculo de abatimento
        assertEquals(new BigDecimal("-50.00"), createdDebitTransaction.getAmount());
        assertEquals(new BigDecimal("-50.00"), createdDebitTransaction.getBalance());

        // Não deve ter tentado buscar dívidas para abatimento (só ocorre para pagamentos/04)
        verify(transactionRepository, never()).findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(anyLong(), anyList(), any());
    }
}

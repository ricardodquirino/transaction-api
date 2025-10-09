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
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final OperationTypeRepository operationTypeRepository;

    /**
     * Cria e persiste uma {@link Transaction} aplicando as regras de negócio por tipo de operação.
     * <p>
     * Regras de negócio (por {@code operationCode}):
     * <ul>
     *   <li><b>"01", "02", "03"</b> (débitos): o valor informado em {@code amount} é convertido para negativo
     *       ({@code amount.abs().negate()}) e utilizado tanto em {@code amount} quanto em {@code balance}.
     *       Ou seja, a transação de débito nasce com {@code amount == balance} (ambos negativos).</li>
     *   <li><b>"04"</b> (crédito/pagamento): o valor informado em {@code amount} é convertido para positivo
     *       ({@code amount.abs()}) e utilizado tanto em {@code amount} quanto em {@code balance}.
     *       Em seguida, este pagamento é aplicado sobre as dívidas da mesma conta por meio de
     *       {@link #calculateBalance(Transaction)}, abatendo o saldo do pagamento nas dívidas elegíveis
     *       (tipos 01/02/03 com {@code balance < 0}) em ordem decrescente de {@code eventDate}.</li>
     * </ul>
     *
     * <p><b>Validações:</b></p>
     * <ul>
     *   <li>{@code amount} não pode ser {@code null} nem igual a zero; caso contrário, é lançado
     *       {@link IllegalArgumentException} com {@code ErrorMessage.TRANSACTION_AMOUNT_ZERO}.</li>
     *   <li>A conta deve existir para o {@code accountDocumentNumber} informado; caso contrário,
     *       é lançada {@link AccountNotFoundException}.</li>
     *   <li>O tipo de operação deve existir para o {@code operationCode} informado; caso contrário,
     *       é lançada {@link IllegalArgumentException} com {@code ErrorMessage.OPERATION_TYPE_NOT_FOUND}.</li>
     *   <li>Qualquer {@code operationCode} diferente de "01", "02", "03" ou "04" resulta em
     *       {@link IllegalArgumentException} com {@code ErrorMessage.OPERATION_TYPE_UNSUPPORTED}.</li>
     * </ul>
     *
     * <p><b>Efeitos colaterais e persistência:</b></p>
     * <ul>
     *   <li>A transação é construída com {@code eventDate = OffsetDateTime.now()}.</li>
     *   <li>Para operação "04", {@link #calculateBalance(Transaction)} pode alterar o {@code balance}
     *       do pagamento e de dívidas relacionadas antes da persistência final.</li>
     *   <li>Ao término, a transação (já ajustada, se "04") é salva via {@code transactionRepository.save(transaction)} e retornada.</li>
     * </ul>
     *
     * <p><b>Exemplo:</b></p>
     * <pre>{@code
     * // Cria débito (operationCode "01"): amount e balance nascem negativos e iguais
     * Transaction debit = transactionService.create("12345678900", "01", new BigDecimal("150.00"));
     *
     * // Cria pagamento (operationCode "04"): amount e balance nascem positivos;
     * // em seguida, calculateBalance() abate esse saldo nas dívidas 01/02/03 da mesma conta.
     * Transaction payment = transactionService.create("12345678900", "04", new BigDecimal("200.00"));
     * }</pre>
     *
     * @param accountDocumentNumber número do documento da conta (CPF/CNPJ) para associar à transação.
     * @param operationCode código da operação: "01", "02", "03" (débitos) ou "04" (crédito/pagamento).
     * @param amount valor informado da transação (positivo); será normalizado conforme o tipo:
     *               débitos tornam-se negativos e crédito torna-se positivo.
     * @return a {@link Transaction} persistida, com {@code amount} e {@code balance} conforme a regra,
     *         e, no caso de "04", já com o eventual abatimento aplicado sobre dívidas.
     *
     * @throws IllegalArgumentException se {@code amount} for {@code null} ou igual a zero;
     *                                  se o tipo de operação não existir ou não for suportado.
     * @throws AccountNotFoundException se a conta com {@code accountDocumentNumber} não for encontrada.
     *
     * @see #calculateBalance(Transaction)
     */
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
                .balance(signed)
                .eventDate(OffsetDateTime.now())
                .build();

        if(operationCode.equals("04")) {
            calculateBalance(transaction);
        }

        return transactionRepository.save(transaction);
    }

    public java.util.List<Transaction> findByAccountDocumentNumber(String accountDocumentNumber) {
        if (!accountRepository.existsByDocumentNumber(accountDocumentNumber)) {
            throw new AccountNotFoundException(accountDocumentNumber);
        }
        return transactionRepository.findByAccount_DocumentNumberOrderByEventDateDesc(accountDocumentNumber);
    }

    /**
     * Realiza o cálculo e atualização dos saldos entre uma transação de pagamento e suas dívidas associadas.
     * <p>
     * Este método aplica o saldo positivo de um pagamento em todas as dívidas (transações com saldo negativo)
     * da mesma conta, respeitando a ordem decrescente da data do evento (eventDate).
     * <br>
     * A lógica segue o fluxo:
     * <ul>
     *   <li>Seleciona apenas dívidas com operationCode "01", "02" ou "03" e saldo negativo;</li>
     *   <li>Aplica o saldo do pagamento sobre as dívidas até que o pagamento seja totalmente consumido;</li>
     *   <li>Atualiza os saldos de ambas as transações (dívida e pagamento) a cada iteração;</li>
     *   <li>Salva cada dívida ajustada e, ao final, o pagamento com o saldo remanescente.</li>
     * </ul>
     *
     * <p><b>Regras principais:</b></p>
     * <ul>
     *   <li>Se o pagamento for {@code null}, não tiver conta associada, ou seu saldo for nulo ou menor/igual a zero, o método retorna imediatamente.</li>
     *   <li>Somente transações de dívida com saldo negativo são consideradas elegíveis para abatimento.</li>
     *   <li>O valor da diferença entre o saldo da dívida e o saldo do pagamento define o comportamento:
     *     <ul>
     *       <li>Se a diferença ≥ 0 → a dívida é quitada (saldo = 0).</li>
     *       <li>Se a diferença < 0 → parte da dívida permanece (saldo negativo).</li>
     *       <li>Se a diferença ≤ 0 → o pagamento é totalmente consumido (saldo = 0).</li>
     *       <li>Se a diferença > 0 → sobra saldo no pagamento.</li>
     *     </ul>
     *   </li>
     * </ul>
     *
     * <p><b>Exemplo de uso:</b></p>
     * <pre>{@code
     * Transaction payment = new Transaction();
     * payment.setAccount(account);
     * payment.setBalance(new BigDecimal("100.00"));
     * calculateBalance(payment);
     * }</pre>
     *
     * <p><b>Considerações transacionais:</b></p>
     * <ul>
     *   <li>O método é anotado com {@Transactional}, garantindo que todas as atualizações
     *       de saldo (dívida e pagamento) sejam aplicadas atomicamente.</li>
     *   <li>Caso ocorra qualquer exceção durante o processo, todas as alterações serão revertidas.</li>
     * </ul>
     *
     * @param payment a transação de pagamento (com saldo positivo) que será usada para abater dívidas da mesma conta.
     * @throws IllegalStateException se houver inconsistência nos dados de saldo ou conta.
     */
    @Transactional
    private void calculateBalance(Transaction payment) {
        if (payment == null || payment.getAccount() == null) return;
        if (payment.getBalance() == null || payment.getBalance().compareTo(BigDecimal.ZERO) <= 0) return;

        final Long accountId = payment.getAccount().getId();
        final BigDecimal ZERO = BigDecimal.ZERO;

        // Dívidas da MESMA conta, somente tipos 01/02/03, saldo negativo, em ordem DESC
        List<Transaction> debtList = transactionRepository
                .findByAccount_IdAndOperationType_OperationCodeInAndBalanceLessThanOrderByEventDateDesc(
                        accountId, List.of("01", "02", "03"), ZERO
                );

        for (Transaction debt : debtList) {

            // Se o pagamento já foi totalmente consumido, encerra
            if (payment.getBalance().compareTo(ZERO) <= 0) {
                break;
            }

            // Se por algum motivo a “dívida” não é negativa, ignora
            if (debt.getBalance() == null || debt.getBalance().compareTo(ZERO) >= 0) {
                continue;
            }

            // diferença = saldo da dívida (negativo) + saldo do pagamento (positivo)
            BigDecimal differenceValue = debt.getBalance().add(payment.getBalance());

            // Atualiza saldo da dívida
            if (differenceValue.compareTo(ZERO) >= 0) {
                debt.setBalance(ZERO);
            } else {
                debt.setBalance(differenceValue);
            }

            // Atualiza saldo do pagamento
            if (differenceValue.compareTo(ZERO) <= 0) {
                payment.setBalance(ZERO);
            } else {
                payment.setBalance(differenceValue);
            }

            // Salva a dívida atualizada a cada iteração
            transactionRepository.save(debt);
        }

        // Salva o pagamento com o saldo restante
        transactionRepository.save(payment);
    }

}

package com.payments.web.controller;

import com.payments.domain.OperationType;
import com.payments.domain.Transaction;
import com.payments.domain.Account;
import com.payments.service.TransactionService;
import com.payments.web.dto.TransactionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    TransactionService service;

    @Test
    void createTransactionPurchaseNegative() throws Exception {
        Account acc = Account.builder().id(1L).documentNumber("12345678900").build();
        OperationType op = OperationType.builder().id(1).operationCode("01").description("Purchase").build();
        Transaction tx = Transaction.builder().id(10L).account(acc).operationType(op)
                .amount(new BigDecimal("-50.00")).eventDate(OffsetDateTime.now()).build();

        when(service.create(eq("12345678900"), eq("01"), eq(new BigDecimal("50.00")))).thenReturn(tx);

        String requestJson = "{\"account_document_number\":\"12345678900\",\"operation_code\":\"01\",\"amount\":50.00}";

        TransactionResponse expected = new TransactionResponse(
                tx.getAccount().getDocumentNumber(),
                tx.getOperationType().getOperationCode(),
                tx.getOperationType().getDescription(),
                tx.getAmount(),
                tx.getBalance(),
                tx.getEventDate()
        );

        mvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(expected)));

        verify(service).create("12345678900", "01", new BigDecimal("50.00"));
    }

    @Test
    void createTransactionCreditPositive() throws Exception {
        Account acc = Account.builder().id(1L).documentNumber("99999999999").build();
        OperationType op = OperationType.builder().id(4).operationCode("04").description("Credit").build();
        Transaction tx = Transaction.builder().id(11L).account(acc).operationType(op)
                .amount(new BigDecimal("60.00")).eventDate(OffsetDateTime.now()).build();

        when(service.create(eq("99999999999"), eq("04"), eq(new BigDecimal("60.00")))).thenReturn(tx);

        String requestJson = "{\"account_document_number\":\"99999999999\",\"operation_code\":\"04\",\"amount\":60.00}";

        TransactionResponse expected = new TransactionResponse(
                tx.getAccount().getDocumentNumber(),
                tx.getOperationType().getOperationCode(),
                tx.getOperationType().getDescription(),
                tx.getAmount(),
                tx.getBalance(),
                tx.getEventDate()
        );

        mvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(expected)));

        verify(service).create("99999999999", "04", new BigDecimal("60.00"));
    }
}
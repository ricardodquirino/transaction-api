package com.payments.web.controller;

import com.payments.domain.OperationType;
import com.payments.service.OperationTypeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OperationTypeController.class)
class OperationTypeControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    OperationTypeService service;

    @Test
    void findAll_returnsListAndStatusOk() throws Exception {
        var o1 = OperationType.builder().id(1).operationCode("01").description("Purchase").build();
        var o2 = OperationType.builder().id(4).operationCode("04").description("Credit").build();

        when(service.findAll()).thenReturn(List.of(o1, o2));

        mvc.perform(get("/operation-types")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].operationCode").value("01"))
                .andExpect(jsonPath("$[0].description").value("Purchase"))
                .andExpect(jsonPath("$[1].operationCode").value("04"))
                .andExpect(jsonPath("$[1].description").value("Credit"));

        verify(service).findAll();
    }
}
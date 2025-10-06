package com.payments.web.controller;

import com.payments.service.OperationTypeService;
import com.payments.web.dto.OperationTypeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/operation-types")
@RequiredArgsConstructor
public class OperationTypeController {

    private final OperationTypeService service;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<OperationTypeResponse> listAll() {
        return service.findAll()
                .stream()
                .map(OperationTypeResponse::fromEntity)
                .toList();
    }
}

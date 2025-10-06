package com.payments.service.impl;

import com.payments.domain.OperationType;
import com.payments.service.OperationTypeService;
import com.payments.repository.OperationTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationTypeServiceImpl implements OperationTypeService {

    private final OperationTypeRepository operationTypeRepository;


    public List<OperationType> findAll() {
        return operationTypeRepository.findAll();
    }
}

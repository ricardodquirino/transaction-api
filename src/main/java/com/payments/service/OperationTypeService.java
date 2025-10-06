package com.payments.service;


import com.payments.domain.OperationType;

import java.util.List;


public interface OperationTypeService {
    List<OperationType> findAll() ;
}

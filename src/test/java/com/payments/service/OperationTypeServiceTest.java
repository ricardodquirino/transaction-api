package com.payments.service;

import com.payments.domain.OperationType;
import com.payments.repository.OperationTypeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.payments.service.impl.OperationTypeServiceImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OperationTypeServiceTest {

    @Mock
    private OperationTypeRepository repository;

    @InjectMocks
    private OperationTypeServiceImpl service;

    @Test
    void findAll_shouldReturnAllOperationTypes() {
        OperationType o1 = mock(OperationType.class);
        OperationType o2 = mock(OperationType.class);
        List<OperationType> list = List.of(o1, o2);

        when(repository.findAll()).thenReturn(list);

        var result = service.findAll();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertSame(list, result);
        verify(repository).findAll();
    }

    @Test
    void findAll_shouldReturnEmptyListWhenNone() {
        List<OperationType> empty = List.of();

        when(repository.findAll()).thenReturn(empty);

        var result = service.findAll();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(repository).findAll();
    }
}
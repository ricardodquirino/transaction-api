package com.payments.domain;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "operationstypes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OperationType {
    @Id
    @Column(name = "operationtype_id")
    private Integer id;

    @Column(nullable = false)
    private String description;

    @Column(name = "operation_code", nullable = false, length = 2)
    private String operationCode;
}

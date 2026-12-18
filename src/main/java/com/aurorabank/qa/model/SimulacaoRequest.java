package com.aurorabank.qa.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SimulacaoRequest {

    private BigDecimal valor;
    private Integer parcelas;
}
package com.aurorabank.qa.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmprestimoRequest {

    private Long contaId;
    private BigDecimal valor;
    private Integer parcelas;
    private String email;
    private String senha;
    private String motivo;
}
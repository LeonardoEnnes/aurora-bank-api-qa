package com.aurorabank.qa.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class Cliente {

    private String nome;
    private String cpf;
    private String email;
    private String dataNascimento;
    private BigDecimal rendaMensal;
    private String senha;
}
package com.aurorabank.qa.factory;

import com.aurorabank.qa.database.LimpezaBanco;
import com.aurorabank.qa.model.Cliente;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class ClienteFactory {

    private ClienteFactory() {
    }

    public static Cliente comRenda(String renda) {
        return Cliente.builder()
                .nome("Cliente QA")
                .cpf(cpfValido())
                .email("qa-" + UUID.randomUUID() + LimpezaBanco.DOMINIO)
                .dataNascimento("1990-01-01")
                .rendaMensal(new BigDecimal(renda))
                .senha("Senha@123")
                .build();
    }

    private static String cpfValido() {
        StringBuilder cpf = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            cpf.append(ThreadLocalRandom.current().nextInt(10));
        }
        cpf.append(digito(cpf));
        cpf.append(digito(cpf));
        return cpf.toString();
    }

    private static int digito(CharSequence base) {
        int soma = 0;
        for (int i = 0; i < base.length(); i++) {
            soma += Character.getNumericValue(base.charAt(i)) * (base.length() + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
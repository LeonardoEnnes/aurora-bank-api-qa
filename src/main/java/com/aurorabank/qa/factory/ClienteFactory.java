package com.aurorabank.qa.factory;

import com.aurorabank.qa.database.LimpezaBanco;
import java.util.concurrent.ThreadLocalRandom;
import java.math.BigDecimal;
import java.util.UUID;

public final class ClienteFactory {

    public record Cliente(String nome, String cpf, String email, String dataNascimento,
                          BigDecimal rendaMensal, String senha) {
    }

    private ClienteFactory() {
    }

    public static Cliente comRenda(String renda) {
        return new Cliente("Cliente QA", cpfValido(),
                "qa-" + UUID.randomUUID() + LimpezaBanco.DOMINIO,
                "1990-01-01", new BigDecimal(renda), "Senha@123");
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
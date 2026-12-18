package com.aurorabank.qa.factory;

import com.aurorabank.qa.factory.ClienteFactory.Cliente;
import com.aurorabank.qa.client.ClienteClient;
import com.aurorabank.qa.client.ContaClient;

import java.math.BigDecimal;

public final class CenarioFactory {

    public record Cenario(Cliente cliente, String token, Long contaId) {
    }

    private CenarioFactory() {
    }

    public static Cenario comContaCorrente(String renda) {
        ClienteClient clientes = new ClienteClient();
        Cliente cliente = ClienteFactory.comRenda(renda);
        clientes.criar(cliente).then().statusCode(201);
        String token = clientes.autenticar(cliente);
        Long contaId = new ContaClient(token).abrir("CORRENTE")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
        return new Cenario(cliente, token, contaId);
    }

    public static Long abrirPoupanca(Cenario cenario, BigDecimal saldoInicial) {
        ContaClient contas = new ContaClient(cenario.token());
        Long id = contas.abrir("POUPANCA").then().statusCode(201).extract().jsonPath().getLong("id");
        if (saldoInicial.signum() > 0) {
            contas.depositar(id, saldoInicial).then().statusCode(200);
        }
        return id;
    }
}
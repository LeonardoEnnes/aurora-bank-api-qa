package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public class SimulacaoValidacaoTest extends BaseTest {

    @Test(description = "simular não cria empréstimo nem altera o saldo")
    public void simulacaoNaoDeveAlterarNada() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        new EmprestimoClient(cenario.token()).simular(EmprestimoClient.corpoSimulacao("10000.00", 12))
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_SIMULACAO));

        verificarSemEfeito(cenario);
    }

    @Test(description = "sem token a simulação é recusada")
    public void naoDeveSimularSemToken() {
        EmprestimoClient.simularSemToken(EmprestimoClient.corpoSimulacao("10000.00", 12))
                .then().statusCode(401)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }

    @Test(description = "simulação continua disponível fora do horário de contratação (20h)")
    public void deveSimularForaDoHorario() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        relogio.fixar("2026-12-14T20:00:00");

        new EmprestimoClient(cenario.token()).simular(EmprestimoClient.corpoSimulacao("10000.00", 12))
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_SIMULACAO));
    }

    @DataProvider(name = "corposInvalidos")
    public Object[][] corposInvalidos() {
        Map<String, Object> semValor = new HashMap<>();
        semValor.put("parcelas", 12);

        Map<String, Object> semParcelas = new HashMap<>();
        semParcelas.put("valor", 10000.00);

        Map<String, Object> valorTexto = new HashMap<>();
        valorTexto.put("valor", "abc");
        valorTexto.put("parcelas", 12);

        Map<String, Object> parcelasTexto = new HashMap<>();
        parcelasTexto.put("valor", 10000.00);
        parcelasTexto.put("parcelas", "doze");

        return new Object[][]{
                {"sem valor", semValor},
                {"sem parcelas", semParcelas},
                {"valor em texto", valorTexto},
                {"parcelas em texto", parcelasTexto},
                {"corpo vazio", new HashMap<String, Object>()}
        };
    }

    @Test(dataProvider = "corposInvalidos", description = "campos ausentes, de tipo errado ou corpo vazio são recusados")
    public void naoDeveSimularComCorpoInvalido(String caso, Map<String, Object> corpo) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        new EmprestimoClient(cenario.token()).simular(corpo).then().statusCode(400);
    }
}
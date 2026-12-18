package com.aurorabank.qa.client;

import com.aurorabank.qa.model.SimulacaoRequest;
import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;

import java.math.BigDecimal;

import static io.restassured.RestAssured.given;

public class SimulacaoClient {

    private static final String PATH = "/api/emprestimos/simulacoes";

    private final String token;

    public SimulacaoClient(String token) {
        this.token = token;
    }

    public static SimulacaoRequest corpo(String valor, int parcelas) {
        return SimulacaoRequest.builder()
                .valor(new BigDecimal(valor))
                .parcelas(parcelas)
                .build();
    }

    /** Aceita o model ou um Map, para os cenários de tipo errado. */
    public Response simular(Object corpo) {
        return given().spec(RequestSpecs.autenticada(token)).body(corpo).when().post(PATH);
    }

    public static Response simularSemToken(Object corpo) {
        return given().spec(RequestSpecs.publica()).body(corpo).when().post(PATH);
    }
}
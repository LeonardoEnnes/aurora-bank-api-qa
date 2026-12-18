package com.aurorabank.qa.client;

import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.math.BigDecimal;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class ContaClient {

    private final String token;

    public ContaClient(String token) {
        this.token = token;
    }

    public Response abrir(String tipo) {
        return requisicao().body(Map.of("tipo", tipo)).post("/api/contas");
    }

    public Response listar() {
        return requisicao().get("/api/contas");
    }

    public Response depositar(Long contaId, Object valor) {
        return requisicao().body(Map.of("valor", valor)).post("/api/contas/{id}/deposito", contaId);
    }

    public BigDecimal saldo(Long contaId) {
        String saldo = listar().then().statusCode(200).extract().jsonPath()
                .getString("find { it.id == " + contaId + " }.saldo");
        return new BigDecimal(saldo);
    }

    private RequestSpecification requisicao() {
        return given().spec(RequestSpecs.autenticada(token));
    }
}
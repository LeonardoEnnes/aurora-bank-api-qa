package com.aurorabank.qa.client;

import io.restassured.specification.RequestSpecification;
import static io.restassured.RestAssured.given;
import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;
import java.util.Map;

public class EmprestimoClient {
    private final String token;

    public EmprestimoClient(String token) {
        this.token = token;
    }

    public Response simular(Object corpo) {
        return requisicao().body(corpo).post("/api/emprestimos/simulacoes");
    }

    public Response simular(Object valor, Object parcelas) {
        return simular(Map.of("valor", valor, "parcelas", parcelas));
    }

    public Response contratar(Object corpo) {
        return requisicao().body(corpo).post("/api/emprestimos");
    }

    private RequestSpecification requisicao() {
        return given().spec(RequestSpecs.autenticada(token));
    }
}

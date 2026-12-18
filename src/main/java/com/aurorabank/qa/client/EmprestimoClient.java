package com.aurorabank.qa.client;

import io.restassured.specification.RequestSpecification;
import static io.restassured.RestAssured.given;
import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.util.Map;

public class EmprestimoClient {
    private final String token;

    public EmprestimoClient(String token) {
        this.token = token;
    }

    public Response horario() {
        return requisicao().get("/api/emprestimos/horario");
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

    public Response listar() {
        return requisicao().get("/api/emprestimos");
    }

    public Response buscar(Long id) {
        return requisicao().get("/api/emprestimos/{id}", id);
    }

    public Response parcelas(Long id) {
        return requisicao().get("/api/emprestimos/{id}/parcelas", id);
    }

    public Response parcelas(Long id, boolean pagas) {
        return requisicao().queryParam("pagas", pagas).get("/api/emprestimos/{id}/parcelas", id);
    }

    public Response pagar(Long id, int numero, Long contaId) {
        return requisicao().body(Map.of("contaId", contaId))
                .post("/api/emprestimos/{id}/parcelas/{numero}/pagamento", id, numero);
    }

    public BigDecimal valorParaPagamento(Long id, int numero) {
        String valor = parcelas(id, false).then().statusCode(200).extract().jsonPath()
                .getString("find { it.numero == " + numero + " }.valorParaPagamento");
        return new BigDecimal(valor);
    }

    private RequestSpecification requisicao() {
        return given().spec(RequestSpecs.autenticada(token));
    }
}

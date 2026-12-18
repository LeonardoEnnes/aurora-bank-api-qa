package com.aurorabank.qa.client;

import com.aurorabank.qa.model.SimulacaoRequest;
import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.util.Map;
import static io.restassured.RestAssured.given;

public class EmprestimoClient {

    private static final String SIMULACOES = "/api/emprestimos/simulacoes";

    private final String token;

    public EmprestimoClient(String token) {
        this.token = token;
    }

    public static SimulacaoRequest corpoSimulacao(String valor, int parcelas) {
        return SimulacaoRequest.builder()
                .valor(new BigDecimal(valor))
                .parcelas(parcelas)
                .build();
    }

    public Response horario() {
        return requisicao().get("/api/emprestimos/horario");
    }

    /** Aceita o model ou um Map, para os cenários de tipo errado. */
    public Response simular(Object corpo) {
        return requisicao().body(corpo).post(SIMULACOES);
    }

    public static Response simularSemToken(Object corpo) {
        return given().spec(RequestSpecs.publica()).body(corpo).post(SIMULACOES);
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
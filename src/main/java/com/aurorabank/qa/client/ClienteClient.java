package com.aurorabank.qa.client;

import com.aurorabank.qa.model.Cliente;
import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;

import java.util.Map;

import static io.restassured.RestAssured.given;

public class ClienteClient {

    public Response criar(Cliente cliente) {
        return given().spec(RequestSpecs.publica()).body(cliente).post("/api/clientes");
    }

    public String autenticar(Cliente cliente) {
        return given().spec(RequestSpecs.publica())
                .body(Map.of("cpf", cliente.getCpf(), "senha", cliente.getSenha()))
                .post("/api/auth/login")
                .then().statusCode(200)
                .extract().path("token");
    }
}

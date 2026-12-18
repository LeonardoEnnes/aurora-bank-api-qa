package com.aurorabank.qa.client;

import com.aurorabank.qa.factory.ClienteFactory.Cliente;
import static io.restassured.RestAssured.given;
import com.aurorabank.qa.specs.RequestSpecs;
import io.restassured.response.Response;
import java.util.Map;

public class ClienteClient {

    public Response criar(Cliente cliente) {
        return given().spec(RequestSpecs.publica()).body(cliente).post("/api/clientes");
    }

    public String autenticar(Cliente cliente) {
        return given().spec(RequestSpecs.publica())
                .body(Map.of("cpf", cliente.cpf(), "senha", cliente.senha()))
                .post("/api/auth/login")
                .then().statusCode(200)
                .extract().path("token");
    }
}

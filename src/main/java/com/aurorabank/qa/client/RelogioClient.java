package com.aurorabank.qa.client;

import static io.restassured.RestAssured.given;
import com.aurorabank.qa.specs.RequestSpecs;
import java.util.Map;

public class RelogioClient {
    private static final String PATH = "/api/suporte/relogio";

    public void fixar(String dataHora) {
        given().spec(RequestSpecs.publica())
                .body(Map.of("dataHora", dataHora, "fixo", true))
                .put(PATH)
                .then().statusCode(200);
    }

    public void restaurar() {
        given().spec(RequestSpecs.publica()).delete(PATH).then().statusCode(200);
    }
}

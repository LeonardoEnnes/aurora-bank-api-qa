package com.aurorabank.qa.specs;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.JsonConfig;
import io.restassured.http.ContentType;
import io.restassured.common.config.NumberReturnType;
import io.restassured.specification.RequestSpecification;

public class RequestSpecs {

    private RequestSpecs () {}

    public static RequestSpecification publica() {
        return new RequestSpecBuilder()
                .setBaseUri(System.getProperty("baseUrl", "http://localhost:8080"))
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setConfig(RestAssured.config()
                        .jsonConfig(JsonConfig.jsonConfig().numberReturnType(NumberReturnType.BIG_DECIMAL)))
                .build();
    }

    public static RequestSpecification autenticada(String token) {
        return new RequestSpecBuilder()
                .addRequestSpecification(publica())
                .addHeader("Authorization", "Bearer " + token)
                .build();
    }
}

package com.aurorabank.qa.factory;

import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.model.EmprestimoRequest;
import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;

public final class EmprestimoFactory {

    public record EmprestimoCriado(Long id, BigDecimal valorParcela) {
    }

    private EmprestimoFactory() {
    }

    public static EmprestimoRequest padrao(Cenario cenario, String valor, int parcelas) {
        return EmprestimoRequest.builder()
                .contaId(cenario.contaId())
                .valor(new BigDecimal(valor))
                .parcelas(parcelas)
                .email(cenario.cliente().getEmail())
                .senha(cenario.cliente().getSenha())
                .build();
    }

    public static EmprestimoCriado contratar(Cenario cenario, String valor, int parcelas) {
        JsonPath json = new EmprestimoClient(cenario.token())
                .contratar(padrao(cenario, valor, parcelas))
                .then().statusCode(201)
                .extract().jsonPath();
        return new EmprestimoCriado(json.getLong("id"), new BigDecimal(json.getString("valorParcela")));
    }
}
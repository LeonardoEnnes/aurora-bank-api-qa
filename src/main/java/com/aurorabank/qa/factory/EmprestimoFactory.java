package com.aurorabank.qa.factory;

import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.client.EmprestimoClient;
import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public final class EmprestimoFactory {

    public record EmprestimoCriado(Long id, BigDecimal valorParcela) {
    }

    private EmprestimoFactory() {
    }

    /** Payload válido e mutável: o teste altera só o campo que quer quebrar. */
    public static Map<String, Object> padrao(Cenario cenario, String valor, int parcelas) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("contaId", cenario.contaId());
        corpo.put("valor", new BigDecimal(valor));
        corpo.put("parcelas", parcelas);
        corpo.put("email", cenario.cliente().email());
        corpo.put("senha", cenario.cliente().senha());
        return corpo;
    }

    /** Contrata um emprstimo valido (abaixo de R$ 20.000, que n exige motivo) e devolve o que os testes usam. */
    public static EmprestimoCriado contratar(Cenario cenario, String valor, int parcelas) {
        JsonPath json = new EmprestimoClient(cenario.token())
                .contratar(padrao(cenario, valor, parcelas))
                .then().statusCode(201)
                .extract().jsonPath();
        return new EmprestimoCriado(json.getLong("id"), new BigDecimal(json.getString("valorParcela")));
    }
}
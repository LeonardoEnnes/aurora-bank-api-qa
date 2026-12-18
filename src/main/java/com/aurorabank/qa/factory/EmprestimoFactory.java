package com.aurorabank.qa.factory;

import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public final class EmprestimoFactory {

    private EmprestimoFactory() {
    }

    public static Map<String, Object> padrao(Cenario cenario, String valor, int parcelas) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("contaId", cenario.contaId());
        corpo.put("valor", new BigDecimal(valor));
        corpo.put("parcelas", parcelas);
        corpo.put("email", cenario.cliente().email());
        corpo.put("senha", cenario.cliente().senha());
        return corpo;
    }
}
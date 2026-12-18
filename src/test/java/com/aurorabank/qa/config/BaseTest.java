package com.aurorabank.qa.config;

import com.aurorabank.qa.client.RelogioClient;
import com.aurorabank.qa.database.LimpezaBanco;
import io.restassured.RestAssured;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import java.time.LocalDateTime;
import com.aurorabank.qa.client.ContaClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

public abstract class BaseTest {

    protected static final String HORARIO_COMERCIAL = "2026-12-14T10:00:00";
    protected static final String SCHEMA_EMPRESTIMO = "schemas/emprestimo.json";
    protected static final String SCHEMA_PARCELA = "schemas/parcela.json";
    protected static final String SCHEMA_SIMULACAO = "schemas/simulacao.json";
    protected static final String SCHEMA_HORARIO = "schemas/horario.json";
    protected static final String SCHEMA_ERRO = "schemas/erro.json";
    protected final RelogioClient relogio = new RelogioClient();

    @BeforeSuite(alwaysRun = true)
    public void configurar() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        LimpezaBanco.limpar();
    }

    @BeforeMethod(alwaysRun = true)
    public void fixarRelogio() {
        relogio.fixar(HORARIO_COMERCIAL);
    }

    @AfterMethod(alwaysRun = true)
    public void restaurarAmbiente() {
        try {
            relogio.restaurar();
        } finally {
            LimpezaBanco.limpar();
        }
    }

    /** A parcela N vence N meses depois da contratação: com isso o relógio fica na data de vencimento. */
    protected void irParaMesesDepoisDaContratacao(int meses) {
        relogio.fixar(LocalDateTime.parse(HORARIO_COMERCIAL).plusMonths(meses).toString());
    }

    protected void irParaDiasDepoisDaContratacao(int dias) {
        relogio.fixar(LocalDateTime.parse(HORARIO_COMERCIAL).plusDays(dias).toString());
    }

    protected void verificarSemEfeito(Cenario cenario) {
        assertThat(new ContaClient(cenario.token()).saldo(cenario.contaId())).isEqualByComparingTo("0");
        new EmprestimoClient(cenario.token()).listar()
                .then().statusCode(200).body("size()", equalTo(0));
    }
}
package com.aurorabank.qa.config;

import com.aurorabank.qa.client.RelogioClient;
import com.aurorabank.qa.database.LimpezaBanco;
import io.restassured.RestAssured;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import java.time.LocalDateTime;

public abstract class BaseTest {

    protected static final String HORARIO_COMERCIAL = "2026-12-14T10:00:00";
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
}
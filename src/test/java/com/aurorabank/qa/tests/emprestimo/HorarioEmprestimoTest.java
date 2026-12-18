package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.factory.EmprestimoFactory.EmprestimoCriado;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;

public class HorarioEmprestimoTest extends BaseTest {

    private static final String DIA = "2026-12-14T";
    private static final String MENSAGEM =
            "Empréstimo só pode ser solicitado entre 8h e 19h. Por favor, tente novamente dentro desse horário";

    private void tentarContratarAs(String hora, int statusEsperado) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        relogio.fixar(DIA + hora);

        var resposta = new EmprestimoClient(cenario.token())
                .contratar(EmprestimoFactory.padrao(cenario, "1000.00", 12))
                .then().statusCode(statusEsperado);

        if (statusEsperado == 422) {
            resposta.body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
            resposta.body("mensagem", equalTo(MENSAGEM));
            verificarSemEfeito(cenario);
        } else {
            resposta.body(matchesJsonSchemaInClasspath(SCHEMA_EMPRESTIMO));
            resposta.body("status", equalTo("ATIVO"));
        }
    }

    @DataProvider(name = "antesDaAbertura")
    public Object[][] antesDaAbertura() {
        return new Object[][]{{"07:59:59"}, {"00:00:00"}};
    }

    @Test(dataProvider = "antesDaAbertura", description = "antes das 8h bloqueia, com a mensagem da US")
    public void naoDeveContratarAntesDas8h(String hora) {
        tentarContratarAs(hora, 422);
    }

    @DataProvider(name = "dentroDaJanela")
    public Object[][] dentroDaJanela() {
        return new Object[][]{{"08:00:00"}, {"18:59:59"}};
    }

    @Test(dataProvider = "dentroDaJanela", description = "às 8h (inclusive) e até 18:59:59 permite")
    public void deveContratarDentroDaJanela(String hora) {
        tentarContratarAs(hora, 201);
    }

    @Test(description = "às 19:00:00 a API bloqueia (a US diz 'das 8h às 19h', é ambígua)")
    public void deveBloquearAs19h() {
        tentarContratarAs("19:00:00", 422);
    }

    @DataProvider(name = "depoisDoFechamento")
    public Object[][] depoisDoFechamento() {
        return new Object[][]{{"19:00:01"}, {"23:59:59"}};
    }

    @Test(dataProvider = "depoisDoFechamento", description = "depois das 19h bloqueia")
    public void naoDeveContratarDepoisDas19h(String hora) {
        tentarContratarAs(hora, 422);
    }

    @DataProvider(name = "horariosDoEndpoint")
    public Object[][] horariosDoEndpoint() {
        return new Object[][]{
                {"07:59:59", false}, {"08:00:00", true}, {"18:59:59", true}, {"19:00:00", false}
        };
    }

    @Test(dataProvider = "horariosDoEndpoint", description = "/horario acompanha a janela e o relógio")
    public void endpointHorarioDeveSeguirORelogio(String hora, boolean permitido) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        relogio.fixar(DIA + hora);

        var resposta = new EmprestimoClient(cenario.token()).horario()
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_HORARIO))
                .body("permitido", equalTo(permitido))
                .body("abertura", startsWith("08:00"))
                .body("fechamento", startsWith("19:00"))
                .body("agora", startsWith(DIA + hora.substring(0, 5)));

        if (permitido) {
            resposta.body("mensagem", nullValue());
        } else {
            resposta.body("mensagem", equalTo(MENSAGEM));
        }
    }

    @Test(description = "pagamento de parcela continua liberado às 20h")
    public void devePagarForaDoHorario() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        relogio.fixar("2027-01-14T20:00:00");

        new EmprestimoClient(cenario.token())
                .pagar(emprestimo.id(), 1, cenario.contaId())
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_PARCELA));
    }
}
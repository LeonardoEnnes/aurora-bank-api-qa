package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.factory.EmprestimoFactory.EmprestimoCriado;
import org.testng.annotations.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

public class VencimentoParcelasTest extends BaseTest {

    private List<String> vencimentosDe(Cenario cenario, EmprestimoCriado emprestimo) {
        return new EmprestimoClient(cenario.token()).parcelas(emprestimo.id())
                .then().statusCode(200)
                .extract().jsonPath().getList("vencimento", String.class);
    }

    @Test(description = "contratando em 31/01, as parcelas vencem no último dia possível de cada mês")
    public void deveAjustarVencimentosDeFimDeMes() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        relogio.fixar("2027-01-31T10:00:00");

        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 12);

        assertThat(vencimentosDe(cenario, emprestimo)).containsExactly(
                "2027-02-28", "2027-03-31", "2027-04-30", "2027-05-31",
                "2027-06-30", "2027-07-31", "2027-08-31", "2027-09-30",
                "2027-10-31", "2027-11-30", "2027-12-31", "2028-01-31");
    }

    @Test(description = "em ano bissexto, 31/01 gera vencimento em 29/02")
    public void deveUsar29DeFevereiroEmBissexto() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        relogio.fixar("2028-01-31T10:00:00");

        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 2);

        assertThat(vencimentosDe(cenario, emprestimo)).containsExactly("2028-02-29", "2028-03-31");
    }

    @Test(description = "contratando no dia 14, as parcelas vencem todo dia 14")
    public void deveManterODiaDaContratacao() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 3);

        assertThat(vencimentosDe(cenario, emprestimo)).containsExactly("2027-01-14", "2027-02-14", "2027-03-14");
    }
}
package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.ContaClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.database.ContaBanco;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.factory.EmprestimoFactory.EmprestimoCriado;
import com.aurorabank.qa.model.EmprestimoRequest;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

public class ContratacaoContaTest extends BaseTest {

    @Test(description = "conta de outro cliente não pode receber o empréstimo")
    public void naoDeveContratarContaDeOutroCliente() {
        Cenario dono = CenarioFactory.comContaCorrente("10000.00");
        Cenario outro = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(dono, "1000.00", 12);
        corpo.setContaId(outro.contaId());

        new EmprestimoClient(dono.token()).contratar(corpo)
                .then().statusCode(403)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        assertThat(new ContaClient(outro.token()).saldo(outro.contaId())).isEqualByComparingTo("0");
        new EmprestimoClient(dono.token()).listar().then().body("size()", equalTo(0));
    }

    @Test(description = "conta inexistente é recusada")
    public void naoDeveContratarContaInexistente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, "1000.00", 12);
        corpo.setContaId(999_999_999L);

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(404)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        new EmprestimoClient(cenario.token()).listar().then().body("size()", equalTo(0));
    }

    @DataProvider(name = "statusNaoAtivos")
    public Object[][] statusNaoAtivos() {
        return new Object[][]{{"BLOQUEADA"}, {"ENCERRADA"}};
    }

    @Test(dataProvider = "statusNaoAtivos", description = "conta bloqueada ou encerrada não recebe o crédito")
    public void naoDeveContratarContaInativa(String status) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        ContaBanco.alterarStatus(cenario.contaId(), status);

        new EmprestimoClient(cenario.token())
                .contratar(EmprestimoFactory.padrao(cenario, "1000.00", 12))
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO))
                .body("mensagem", equalTo("O empréstimo só pode ser creditado em uma conta ativa"));

        new EmprestimoClient(cenario.token()).listar().then().body("size()", equalTo(0));
    }

    @Test(description = "conta bloqueada não paga parcela, e nada é debitado nem baixado")
    public void naoDevePagarComContaBloqueada() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 12);
        Long poupanca = CenarioFactory.abrirPoupanca(cenario, new BigDecimal("5000.00"));
        ContaBanco.alterarStatus(poupanca, "BLOQUEADA");
        irParaMesesDepoisDaContratacao(1);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());

        emprestimos.pagar(emprestimo.id(), 1, poupanca)
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO))
                .body("mensagem", equalTo("O pagamento só pode ser debitado de uma conta ativa"));

        assertThat(new ContaClient(cenario.token()).saldo(poupanca)).isEqualByComparingTo("5000.00");
        emprestimos.parcelas(emprestimo.id(), true).then().body("size()", equalTo(0));
    }
}
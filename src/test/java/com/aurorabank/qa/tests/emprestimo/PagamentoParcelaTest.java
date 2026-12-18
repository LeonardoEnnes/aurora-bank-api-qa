package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.ContaClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.factory.EmprestimoFactory.EmprestimoCriado;
import org.testng.annotations.Test;

import java.math.BigDecimal;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

public class PagamentoParcelaTest extends BaseTest {

    @Test(description = "parcela do mês é debitada pelo valor contratado")
    public void deveDebitarValorContratado() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());
        ContaClient contas = new ContaClient(cenario.token());
        BigDecimal saldoAntes = contas.saldo(cenario.contaId());
        irParaMesesDepoisDaContratacao(1);

        var parcela = emprestimos.pagar(emprestimo.id(), 1, cenario.contaId())
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_PARCELA))
                .body("paga", equalTo(true))
                .body("antecipada", equalTo(false))
                .extract().jsonPath();

        assertThat(new BigDecimal(parcela.getString("valorPago")))
                .isEqualByComparingTo(emprestimo.valorParcela());
        assertThat(contas.saldo(cenario.contaId()))
                .isEqualByComparingTo(saldoAntes.subtract(emprestimo.valorParcela()));
    }

    @Test(description = "saldo um centavo abaixo do valor devido recusa o pagamento")
    public void naoDevePagarComSaldoUmCentavoAbaixo() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());

        irParaMesesDepoisDaContratacao(1);

        BigDecimal saldoInicial = emprestimos.valorParaPagamento(emprestimo.id(), 1)
                .subtract(new BigDecimal("0.01"));

        Long poupanca = CenarioFactory.abrirPoupanca(cenario, saldoInicial);

        emprestimos.pagar(emprestimo.id(), 1, poupanca).then().statusCode(422);

        assertThat(new ContaClient(cenario.token()).saldo(poupanca)).isEqualByComparingTo(saldoInicial);
        emprestimos.parcelas(emprestimo.id(), true).then().body("size()", equalTo(0));
    }

    @Test(description = "saldo exatamente igual ao valor devido permite o pagamento")
    public void devePagarComSaldoExato() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());
        irParaMesesDepoisDaContratacao(1);
        Long poupanca = CenarioFactory.abrirPoupanca(cenario,
                emprestimos.valorParaPagamento(emprestimo.id(), 1));

        emprestimos.pagar(emprestimo.id(), 1, poupanca)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_PARCELA));

        assertThat(new ContaClient(cenario.token()).saldo(poupanca)).isEqualByComparingTo("0");
    }

    @Test(description = "parcela já paga não pode ser paga de novo")
    public void naoDevePagarParcelaDuasVezes() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());
        ContaClient contas = new ContaClient(cenario.token());
        irParaMesesDepoisDaContratacao(1);

        emprestimos.pagar(emprestimo.id(), 1, cenario.contaId()).then().statusCode(200);
        BigDecimal saldoAposPrimeiro = contas.saldo(cenario.contaId());

        emprestimos.pagar(emprestimo.id(), 1, cenario.contaId())
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        assertThat(contas.saldo(cenario.contaId())).isEqualByComparingTo(saldoAposPrimeiro);
    }

    @Test(description = "empréstimo continua ativo enquanto houver parcela em aberto")
    public void deveManterAtivoComParcelaAberta() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(
                cenario,
                "3000.00",
                2);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());
        irParaMesesDepoisDaContratacao(1);

        emprestimos.pagar(emprestimo.id(), 1, cenario.contaId()).then().statusCode(200);

        var detalhe = emprestimos.buscar(emprestimo.id())
                .then().statusCode(200)
                .body("status", equalTo("ATIVO"))
                .extract().jsonPath();
        assertThat(detalhe.getInt("parcelasPagas")).isEqualTo(1);
    }

    @Test(description = "pagar a última parcela quita o empréstimo")
    public void deveQuitarNaUltimaParcela() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 1); // parcela 1.022, abaixo de 2.000
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());

        // 1.000 de crédito não cobre a parcela: deposita antes de pagar
        new ContaClient(cenario
                .token())
                .depositar(cenario.contaId(),
                        new BigDecimal("500.00"))
                .then().statusCode(200);
        irParaMesesDepoisDaContratacao(1);

        emprestimos.pagar(emprestimo.id(), 1, cenario.contaId()).then().statusCode(200);

        var detalhe = emprestimos.buscar(emprestimo.id())
                .then().statusCode(200)
                .body("status", equalTo("QUITADO"))
                .extract().jsonPath();
        assertThat(detalhe.getInt("parcelasPagas")).isEqualTo(1);
    }

    @Test(description = "parcela inexistente é recusada")
    public void naoDevePagarParcelaInexistente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);

        new EmprestimoClient(cenario.token())
                .pagar(emprestimo.id(), 99, cenario.contaId())
                .then().statusCode(404)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }

    @Test(description = "emprestimo inexistente e recusado")
    public void naoDevePagarEmprestimoInexistente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        new EmprestimoClient(cenario.token())
                .pagar(999_999_999L, 1, cenario.contaId())
                .then().statusCode(404)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }

    @Test(description = "emprestimo de outro cliente e recusado")
    public void naoDevePagarEmprestimoDeOutroCliente() {
        Cenario dono = CenarioFactory.comContaCorrente("10000.00");
        Cenario outro = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(dono, "10000.00", 12);

        new EmprestimoClient(outro.token())
                .pagar(emprestimo.id(), 1, outro.contaId())
                .then().statusCode(403)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }

    @Test(description = "conta de outro cliente não pode ser usada no débito")
    public void naoDevePagarComContaDeOutroCliente() {
        Cenario dono = CenarioFactory.comContaCorrente("10000.00");
        Cenario outro = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(dono, "10000.00", 12);
        irParaMesesDepoisDaContratacao(1);

        new EmprestimoClient(dono.token())
                .pagar(emprestimo.id(), 1, outro.contaId())
                .then().statusCode(403)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        assertThat(new ContaClient(outro.token()).saldo(outro.contaId())).isEqualByComparingTo("0");
    }
}
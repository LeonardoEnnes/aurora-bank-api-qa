package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.ContaClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.factory.EmprestimoFactory.EmprestimoCriado;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

public class AntecipacaoTest extends BaseTest {

    private static final BigDecimal TAXA = new BigDecimal("0.022");

    private BigDecimal valorAntecipado(BigDecimal parcela, int meses) {
        BigDecimal fator = BigDecimal.ONE.add(TAXA).pow(meses, MathContext.DECIMAL128);
        return parcela.divide(fator, MathContext.DECIMAL128).setScale(2, RoundingMode.HALF_UP);
    }

    @Test(description = "exemplo da US: parcela de 957,25 antecipada 3 meses custa 896,75")
    public void deveAplicarDescontoDoExemplo() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        ContaClient contas = new ContaClient(cenario.token());
        BigDecimal saldoAntes = contas.saldo(cenario.contaId());
        assertThat(emprestimo.valorParcela()).isEqualByComparingTo("957.25");

        var parcela = new EmprestimoClient(cenario.token())
                .pagar(emprestimo.id(), 3, cenario.contaId())
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_PARCELA))
                .body("paga", equalTo(true))
                .body("antecipada", equalTo(true))
                .extract().jsonPath();

        assertThat(new BigDecimal(parcela.getString("valorPago"))).isEqualByComparingTo("896.75");
        assertThat(contas.saldo(cenario.contaId())).isEqualByComparingTo(saldoAntes.subtract(new BigDecimal("896.75")));
    }

    @DataProvider(name = "mesesAteOVencimento")
    public Object[][] mesesAteOVencimento() {
        return new Object[][]{{1}, {12}};
    }

    @Test(dataProvider = "mesesAteOVencimento",
            description = "desconto calculado pelos meses até o vencimento (1 mês já antecipa)")
    public void deveCalcularDescontoPorMeses(int meses) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);

        // logo após contratar, a parcela N vence exatamente N meses depois
        var parcela = new EmprestimoClient(cenario.token())
                .pagar(emprestimo.id(), meses, cenario.contaId())
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_PARCELA))
                .body("antecipada", equalTo(true))
                .extract().jsonPath();

        assertThat(new BigDecimal(parcela.getString("valorPago")))
                .isEqualByComparingTo(valorAntecipado(emprestimo.valorParcela(), meses));
    }

    @Test(description = "com menos de um mês até o vencimento é pagamento normal, sem desconto")
    public void naoDeveAnteciparComMenosDeUmMes() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        irParaDiasDepoisDaContratacao(1);

        var parcela = new EmprestimoClient(cenario.token())
                .pagar(emprestimo.id(), 1, cenario.contaId())
                .then().statusCode(200)
                .body("antecipada", equalTo(false))
                .extract().jsonPath();

        assertThat(new BigDecimal(parcela.getString("valorPago"))).isEqualByComparingTo(emprestimo.valorParcela());
    }

    @Test(description = "saldo um centavo abaixo do valor com desconto recusa a antecipação")
    public void naoDeveAnteciparSaldoUmCentavoAbaixo() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());
        BigDecimal saldoInicial = valorAntecipado(emprestimo.valorParcela(), 3).subtract(new BigDecimal("0.01"));
        Long poupanca = CenarioFactory.abrirPoupanca(cenario, saldoInicial);

        emprestimos.pagar(emprestimo.id(), 3, poupanca).then().statusCode(422);

        assertThat(new ContaClient(cenario.token()).saldo(poupanca)).isEqualByComparingTo(saldoInicial);
        emprestimos.parcelas(emprestimo.id(), true).then().body("size()", equalTo(0));
    }

    @Test(description = "saldo igual ao valor com desconto permite antecipar, mesmo abaixo da parcela")
    public void deveAnteciparComSaldoExato() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "10000.00", 12);
        Long poupanca = CenarioFactory.abrirPoupanca(cenario, valorAntecipado(emprestimo.valorParcela(), 3));

        new EmprestimoClient(cenario.token()).pagar(emprestimo.id(), 3, poupanca).then().statusCode(200);

        assertThat(new ContaClient(cenario.token()).saldo(poupanca)).isEqualByComparingTo("0");
    }
}
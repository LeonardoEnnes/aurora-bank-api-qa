package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.client.SimulacaoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import io.restassured.path.json.JsonPath;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

public class PoliticaCreditoTest extends BaseTest {

    private static final BigDecimal TAXA = new BigDecimal("0.022");

    /** Tabela Price calculada de forma independente da API. */
    private BigDecimal parcelaPrice(BigDecimal valor, int parcelas) {
        BigDecimal fator = BigDecimal.ONE.add(TAXA).pow(parcelas, MathContext.DECIMAL128);
        return valor.multiply(TAXA, MathContext.DECIMAL128).multiply(fator, MathContext.DECIMAL128)
                .divide(fator.subtract(BigDecimal.ONE), MathContext.DECIMAL128)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private JsonPath simular(Cenario cenario, String valor, int parcelas) {
        return new SimulacaoClient(cenario.token())
                .simular(SimulacaoClient.corpo(valor, parcelas))
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_SIMULACAO))
                .extract().jsonPath();
    }

    private BigDecimal decimal(JsonPath json, String campo) {
        return new BigDecimal(json.getString(campo));
    }

    @DataProvider(name = "valoresInvalidos")
    public Object[][] valoresInvalidos() {
        return new Object[][]{{"999.99"}, {"100000.01"}, {"0.00"}, {"-1000.00"}, {"1000.001"}};
    }

    @Test(dataProvider = "valoresInvalidos", description = "valor fora de 1.000 a 100.000 ou com 3 casas é recusado")
    public void naoDeveSimularComValorInvalido(String valor) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        new SimulacaoClient(cenario.token()).simular(SimulacaoClient.corpo(valor, 12))
                .then().statusCode(400)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }

    @DataProvider(name = "parcelasInvalidas")
    public Object[][] parcelasInvalidas() {
        return new Object[][]{{0}, {49}, {-1}};
    }

    @Test(dataProvider = "parcelasInvalidas", description = "parcelas fora de 1 a 48 são recusadas")
    public void naoDeveSimularComParcelasInvalidas(int parcelas) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        new SimulacaoClient(cenario.token()).simular(SimulacaoClient.corpo("10000.00", parcelas))
                .then().statusCode(400)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }

    @Test(description = "parcelas fracionadas (12.7) deveriam ser recusadas, não truncadas")
    public void naoDeveAceitarParcelasFracionadas() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        Map<String, Object> corpo = Map.of("valor", new BigDecimal("10000.00"), "parcelas", 12.7);

        new SimulacaoClient(cenario.token()).simular(corpo)
                .then().statusCode(400);
    }

    @Test(description = "exemplo da US: R$ 10.000 em 12x dá parcela de 957,25 e total de 11.487,00")
    public void deveCalcularExemploDaUS() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        JsonPath json = simular(cenario, "10000.00", 12);

        assertThat(decimal(json, "valorParcela")).isEqualByComparingTo("957.25");
        assertThat(decimal(json, "valorTotal")).isEqualByComparingTo("11487.00");
    }

    @DataProvider(name = "calculos")
    public Object[][] calculos() {
        return new Object[][]{{"1000.00", 1}, {"20000.00", 24}, {"100000.00", 48}};
    }

    @Test(dataProvider = "calculos", description = "parcela pela tabela Price a 2,2% e total = parcela × prazo")
    public void deveCalcularParcelaETotal(String valor, int parcelas) {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        JsonPath json = simular(cenario, valor, parcelas);

        BigDecimal parcela = decimal(json, "valorParcela");
        assertThat(parcela).isCloseTo(parcelaPrice(new BigDecimal(valor), parcelas), within(new BigDecimal("0.01")));
        assertThat(decimal(json, "valorTotal")).isEqualByComparingTo(parcela.multiply(BigDecimal.valueOf(parcelas)));
        assertThat(decimal(json, "taxaMensal")).isEqualByComparingTo("0.022");
    }

    @Test(description = "renda de 15.000,00 ainda está na faixa de 20%")
    public void deveUsar20PorCentoEm15Mil() {
        Cenario cenario = CenarioFactory.comContaCorrente("15000.00");

        JsonPath json = simular(cenario, "10000.00", 12);

        assertThat(decimal(json, "percentualComprometimento")).isEqualByComparingTo("0.20");
        assertThat(decimal(json, "parcelaMaxima")).isEqualByComparingTo("3000.00");
    }

    @Test(description = "renda acima de 15.000,00 passa para 50%")
    public void deveUsar50PorCentoAcimaDe15Mil() {
        Cenario cenario = CenarioFactory.comContaCorrente("15000.01");

        JsonPath json = simular(cenario, "10000.00", 12);

        assertThat(decimal(json, "percentualComprometimento")).isEqualByComparingTo("0.50");
    }

    @Test(description = "parcela exatamente igual a 20% da renda é aprovada")
    public void deveAprovarParcelaNoLimite() {
        Cenario cenario = CenarioFactory.comContaCorrente("5110.00"); // 20% = 1.022,00

        JsonPath json = simular(cenario, "1000.00", 1);

        assertThat(decimal(json, "valorParcela")).isEqualByComparingTo("1022.00");
        assertThat(json.getBoolean("aprovado")).isTrue();
        assertThat(json.getString("motivoReprovacao")).isNull();
    }

    @Test(description = "parcela um centavo acima de 20% da renda é reprovada, com o motivo")
    public void deveReprovarUmCentavoAcima() {
        Cenario cenario = CenarioFactory.comContaCorrente("5109.95"); // 20% = 1.021,99

        JsonPath json = simular(cenario, "1000.00", 1);

        assertThat(json.getBoolean("aprovado")).isFalse();
        assertThat(json.getString("motivoReprovacao")).contains("20%");
    }

    @Test(description = "contratar com a parcela exatamente no limite funciona")
    public void deveContratarParcelaNoLimite() {
        Cenario cenario = CenarioFactory.comContaCorrente("5110.00");

        var emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 1);

        assertThat(emprestimo.valorParcela()).isEqualByComparingTo("1022.00");
    }

    @Test(description = "reprovado pela política não contrata e não credita nada")
    public void naoDeveContratarReprovado() {
        Cenario cenario = CenarioFactory.comContaCorrente("5109.95");

        new EmprestimoClient(cenario.token())
                .contratar(EmprestimoFactory.padrao(cenario, "1000.00", 1))
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO))
                .body("mensagem", containsString("20%"));

        verificarSemEfeito(cenario);
    }

    @Test(description = "a simulação deve somar as parcelas dos emprestimos ativos ao comprometimento")
    public void deveSomarEmprestimoAtivo() {
        Cenario cenario = CenarioFactory.comContaCorrente("5110.00"); // limite de 1.022,00 por mês
        EmprestimoFactory.contratar(cenario, "1000.00", 1);

        JsonPath json = simular(cenario, "1000.00", 1);

        assertThat(json.getBoolean("aprovado")).isFalse();
    }

    @Test(description = "nao pode contratar um segundo empréstimo que estoura a renda somando as parcelas")
    public void naoDeveContratarSegundoQueEstouraARenda() {
        Cenario cenario = CenarioFactory.comContaCorrente("5110.00");
        EmprestimoFactory.contratar(cenario, "1000.00", 1);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());

        emprestimos.contratar(EmprestimoFactory.padrao(cenario, "1000.00", 1)).then().statusCode(422);

        emprestimos.listar().then().body("size()", equalTo(1));
    }
}
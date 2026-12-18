package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.ContaClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.model.EmprestimoRequest;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

public class ContratacaoTest extends BaseTest {

    @Test(description = "contratação válida credita o valor na hora e fica ATIVO")
    public void deveCreditarNaHora() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        ContaClient contas = new ContaClient(cenario.token());
        BigDecimal saldoAntes = contas.saldo(cenario.contaId());

        new EmprestimoClient(cenario.token())
                .contratar(EmprestimoFactory.padrao(cenario, "10000.00", 12))
                .then().statusCode(201)
                .body(matchesJsonSchemaInClasspath(SCHEMA_EMPRESTIMO))
                .body("status", equalTo("ATIVO"));

        assertThat(contas.saldo(cenario.contaId()))
                .isEqualByComparingTo(saldoAntes.add(new BigDecimal("10000.00")));
    }

    @Test(description = "senha que não confere recusa a solicitação")
    public void naoDeveContratarComSenhaIncorreta() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, "10000.00", 12);
        corpo.setSenha("SenhaErrada@1");

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        verificarSemEfeito(cenario);
    }

    @Test(description = "solicitação sem senha é recusada")
    public void naoDeveContratarSemSenha() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, "10000.00", 12);
        corpo.setSenha(null);

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(anyOf(is(400), is(422)));

        verificarSemEfeito(cenario);
    }

    @Test(description = "e-mail diferente do cadastro recusa a solicitação")
    public void naoDeveContratarComEmailDiferente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, "10000.00", 12);
        corpo.setEmail("outro@qa-automacao.test");

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        verificarSemEfeito(cenario);
    }

    @DataProvider(name = "motivoObrigatorio")
    public Object[][] motivoObrigatorio() {
        return new Object[][]{
                {"20000.01", null},
                {"20000.01", "   "}
        };
    }

    @Test(dataProvider = "motivoObrigatorio",
            description = "acima de R$ 20.000,00 exige o motivo (ausente ou em branco)")
    public void naoDeveContratarAcimaDe20milSemMotivo(String valor, String motivo) {
        Cenario cenario = CenarioFactory.comContaCorrente("1000000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, valor, 48);
        corpo.setMotivo(motivo);

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(422)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        verificarSemEfeito(cenario);
    }

    @DataProvider(name = "motivoDispensadoOuInformado")
    public Object[][] motivoDispensadoOuInformado() {
        return new Object[][]{
                {"20000.00", null},
                {"20000.01", "Reforma da casa"},
                {"25000.00", "Capital de giro"}
        };
    }

    @Test(dataProvider = "motivoDispensadoOuInformado",
            description = "até R$ 20.000,00 não exige motivo; acima, com motivo, é aceito")
    public void deveContratarComMotivoOuAte20mil(String valor, String motivo) {
        Cenario cenario = CenarioFactory.comContaCorrente("1000000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, valor, 48);
        corpo.setMotivo(motivo);

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(201)
                .body(matchesJsonSchemaInClasspath(SCHEMA_EMPRESTIMO));
    }

    @Test(description = "motivo com mais de 500 caracteres é inválido")
    public void naoDeveContratarMotivoCom501Caracteres() {
        Cenario cenario = CenarioFactory.comContaCorrente("1000000.00");
        EmprestimoRequest corpo = EmprestimoFactory.padrao(cenario, "25000.00", 48);
        corpo.setMotivo("a".repeat(501));

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(400)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));

        verificarSemEfeito(cenario);
    }
}
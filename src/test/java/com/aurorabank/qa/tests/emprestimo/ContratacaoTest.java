package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.ContaClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

public class ContratacaoTest extends BaseTest {

    @Test(description = "AUR-152: contratação válida credita o valor na hora e fica ATIVO")
    public void deveCreditarValorNaContaNaHora() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        ContaClient contas = new ContaClient(cenario.token());
        BigDecimal saldoAntes = contas.saldo(cenario.contaId());

        new EmprestimoClient(cenario.token())
                .contratar(EmprestimoFactory.padrao(cenario, "10000.00", 12))
                .then().statusCode(201)
                .body("status", equalTo("ATIVO"));

        assertThat(contas.saldo(cenario.contaId()))
                .isEqualByComparingTo(saldoAntes.add(new BigDecimal("10000.00")));
    }

    @Test(description = "AUR-152: senha que não confere recusa a solicitação")
    public void naoDeveContratarComSenhaIncorreta() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        Map<String, Object> corpo = EmprestimoFactory.padrao(cenario, "10000.00", 12);
        corpo.put("senha", "SenhaErrada@1");

        new EmprestimoClient(cenario.token()).contratar(corpo).then().statusCode(422);

        verificarSemEfeito(cenario);
    }

    @Test(description = "AUR-152: solicitação sem senha é recusada")
    public void naoDeveContratarSemSenha() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        Map<String, Object> corpo = EmprestimoFactory.padrao(cenario, "10000.00", 12);
        corpo.remove("senha");

        new EmprestimoClient(cenario.token()).contratar(corpo)
                .then().statusCode(anyOf(is(400), is(422)));

        verificarSemEfeito(cenario);
    }

    @Test(description = "AUR-152: e-mail diferente do cadastro recusa a solicitação")
    public void naoDeveContratarComEmailDiferente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        Map<String, Object> corpo = EmprestimoFactory.padrao(cenario, "10000.00", 12);
        corpo.put("email", "outro@qa-automacao.test");

        new EmprestimoClient(cenario.token()).contratar(corpo).then().statusCode(422);

        verificarSemEfeito(cenario);
    }

    @DataProvider(name = "motivoObrigatorio")
    public Object[][] motivoObrigatorio() {
        return new Object[][]{
                {"20000.01", null},
                {"20000.01", ""},
                {"20000.01", "   "},
                {"25000.00", null}
        };
    }

    @Test(dataProvider = "motivoObrigatorio",
            description = "AUR-152: acima de R$ 20.000,00 exige descrição do motivo")
    public void naoDeveContratarAcimaDe20milSemMotivo(String valor, String motivo) {
        Cenario cenario = CenarioFactory.comContaCorrente("1000000.00");
        Map<String, Object> corpo = EmprestimoFactory.padrao(cenario, valor, 48);
        if (motivo != null) {
            corpo.put("motivo", motivo);
        }

        new EmprestimoClient(cenario.token()).contratar(corpo).then().statusCode(422);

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
            description = "AUR-152: até R$ 20.000,00 não exige motivo; acima, com motivo, é aceito")
    public void deveContratarQuandoMotivoNaoEExigidoOuFoiInformado(String valor, String motivo) {
        Cenario cenario = CenarioFactory.comContaCorrente("1000000.00");
        Map<String, Object> corpo = EmprestimoFactory.padrao(cenario, valor, 48);
        if (motivo != null) {
            corpo.put("motivo", motivo);
        }

        new EmprestimoClient(cenario.token()).contratar(corpo).then().statusCode(201);
    }

    @Test(description = "AUR-152: motivo com mais de 500 caracteres é inválido")
    public void naoDeveContratarComMotivoAcimaDe500Caracteres() {
        Cenario cenario = CenarioFactory.comContaCorrente("1000000.00");
        Map<String, Object> corpo = EmprestimoFactory.padrao(cenario, "25000.00", 48);
        corpo.put("motivo", "a".repeat(501));

        new EmprestimoClient(cenario.token()).contratar(corpo).then().statusCode(400);

        verificarSemEfeito(cenario);
    }

    /** Conta nova começa com saldo zero: nada creditado e nenhum empréstimo gravado. */
    private void verificarSemEfeito(Cenario cenario) {
        assertThat(new ContaClient(cenario.token()).saldo(cenario.contaId())).isEqualByComparingTo("0");
        new EmprestimoClient(cenario.token()).listar()
                .then().statusCode(200).body("size()", equalTo(0));
    }
}
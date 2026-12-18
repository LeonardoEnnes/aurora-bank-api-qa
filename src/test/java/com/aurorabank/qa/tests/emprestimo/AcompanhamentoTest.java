package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.CenarioFactory;
import com.aurorabank.qa.factory.CenarioFactory.Cenario;
import com.aurorabank.qa.factory.EmprestimoFactory;
import com.aurorabank.qa.factory.EmprestimoFactory.EmprestimoCriado;
import org.testng.annotations.Test;

import java.util.List;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

public class AcompanhamentoTest extends BaseTest {

    @Test(description = "lista do mais recente para o mais antigo, só com os empréstimos do cliente")
    public void deveListarDoMaisRecente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        Cenario outro = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado primeiro = EmprestimoFactory.contratar(cenario, "1000.00", 12);
        EmprestimoCriado segundo = EmprestimoFactory.contratar(cenario, "2000.00", 12);
        EmprestimoCriado terceiro = EmprestimoFactory.contratar(cenario, "3000.00", 12);
        EmprestimoFactory.contratar(outro, "1000.00", 12);

        List<Long> ids = new EmprestimoClient(cenario.token()).listar()
                .then().statusCode(200)
                .extract().jsonPath().getList("id", Long.class);

        assertThat(ids).containsExactly(terceiro.id(), segundo.id(), primeiro.id());
    }

    @Test(description = "detalhe do empréstimo traz os dados da contratação")
    public void deveDetalharEmprestimo() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "1000.00", 12);

        new EmprestimoClient(cenario.token()).buscar(emprestimo.id())
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA_EMPRESTIMO))
                .body("id", equalTo(emprestimo.id().intValue()))
                .body("contaId", equalTo(cenario.contaId().intValue()))
                .body("parcelas", equalTo(12))
                .body("status", equalTo("ATIVO"))
                .body("parcelasPagas", equalTo(0));
    }

    @Test(description = "filtro pagas=true e pagas=false separa as parcelas")
    public void deveFiltrarParcelasPagas() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(cenario, "3000.00", 3);
        EmprestimoClient emprestimos = new EmprestimoClient(cenario.token());
        irParaMesesDepoisDaContratacao(1);
        emprestimos.pagar(emprestimo.id(), 1, cenario.contaId()).then().statusCode(200);

        List<Integer> todas = emprestimos.parcelas(emprestimo.id())
                .then().statusCode(200).extract().jsonPath().getList("numero", Integer.class);
        List<Integer> pagas = emprestimos.parcelas(emprestimo.id(), true)
                .then().statusCode(200).extract().jsonPath().getList("numero", Integer.class);
        List<Integer> abertas = emprestimos.parcelas(emprestimo.id(), false)
                .then().statusCode(200).extract().jsonPath().getList("numero", Integer.class);

        assertThat(todas).containsExactly(1, 2, 3);
        assertThat(pagas).containsExactly(1);
        assertThat(abertas).containsExactly(2, 3);
    }

    @Test(description = "empréstimo de outro cliente é recusado no detalhe e nas parcelas")
    public void naoDeveVerEmprestimoDeOutroCliente() {
        Cenario dono = CenarioFactory.comContaCorrente("10000.00");
        Cenario outro = CenarioFactory.comContaCorrente("10000.00");
        EmprestimoCriado emprestimo = EmprestimoFactory.contratar(dono, "1000.00", 12);
        EmprestimoClient doOutro = new EmprestimoClient(outro.token());

        doOutro.buscar(emprestimo.id())
                .then().statusCode(403)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
        doOutro.parcelas(emprestimo.id(), false).then().statusCode(403);
    }

    @Test(description = "empréstimo inexistente devolve 404")
    public void naoDeveVerEmprestimoInexistente() {
        Cenario cenario = CenarioFactory.comContaCorrente("10000.00");

        new EmprestimoClient(cenario.token()).buscar(999_999_999L)
                .then().statusCode(404)
                .body(matchesJsonSchemaInClasspath(SCHEMA_ERRO));
    }
}
package com.aurorabank.qa.tests.emprestimo;

import com.aurorabank.qa.client.ClienteClient;
import com.aurorabank.qa.client.EmprestimoClient;
import com.aurorabank.qa.config.BaseTest;
import com.aurorabank.qa.factory.ClienteFactory;
import com.aurorabank.qa.factory.ClienteFactory.Cliente;
import org.testng.annotations.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

public class SimulacaoTest extends BaseTest {

    private final ClienteClient clientes = new ClienteClient();

    @Test(description = "AUR-150: R$ 10.000 em 12x")
    public void deveCalcularParcelaPelaTabelaPrice() {
        Cliente cliente = ClienteFactory.comRenda("10000.00");
        clientes.criar(cliente).then().statusCode(201);
        EmprestimoClient emprestimos = new EmprestimoClient(clientes.autenticar(cliente));

        var resposta = emprestimos.simular(10000, 12).then().statusCode(200).extract().jsonPath();

        assertThat(resposta.getBoolean("aprovado")).isTrue();
        assertThat(new BigDecimal(resposta.getString("valorParcela"))).isEqualByComparingTo("957.25");
        assertThat(new BigDecimal(resposta.getString("valorTotal"))).isEqualByComparingTo("11487.00");
    }
}
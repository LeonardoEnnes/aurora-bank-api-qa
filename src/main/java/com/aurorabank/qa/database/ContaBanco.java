package com.aurorabank.qa.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** preparando estados que a API não permite criar (conta bloqueada ou encerrada). */
public final class ContaBanco {

    private static final String URL =
            System.getProperty("dbUrl", "jdbc:postgresql://localhost:5432/aurorabank");
    private static final String USUARIO = System.getProperty("dbUser", "aurora");
    private static final String SENHA = System.getProperty("dbPassword", "aurora123");
    private static final String DOMINIO = "%@qa-automacao.test";

    private ContaBanco() {
    }

    public static void alterarStatus(Long contaId, String status) {
        String sql = "UPDATE contas SET status = ? WHERE id = ? "
                + "AND cliente_id IN (SELECT id FROM clientes WHERE email LIKE ?)";
        try (Connection conexao = DriverManager.getConnection(URL, USUARIO, SENHA);
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, status);
            comando.setLong(2, contaId);
            comando.setString(3, DOMINIO);
            int alteradas = comando.executeUpdate();
            if (alteradas != 1) {
                throw new IllegalStateException("Conta " + contaId + " não é de um cliente de teste");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao alterar o status da conta " + contaId, e);
        }
    }
}
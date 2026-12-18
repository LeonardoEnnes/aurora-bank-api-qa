package com.aurorabank.qa.database;

import java.sql.PreparedStatement;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Connection;
import java.util.List;

public final class LimpezaBanco {

    private static final String URL =
            System.getProperty("dbUrl", "jdbc:postgresql://localhost:5432/aurorabank");
    private static final String USUARIO = System.getProperty("dbUser", "aurora");
    private static final String SENHA = System.getProperty("dbPassword", "aurora123");
    public static final String DOMINIO = "@qa-automacao.test";

    private static final String CLIENTES =
            "(SELECT id FROM clientes WHERE email LIKE '%" + DOMINIO + "')";

    private static final List<String> DELETES = List.of(
            "DELETE FROM parcelas_emprestimo WHERE emprestimo_id IN "
                    + "(SELECT id FROM emprestimos WHERE cliente_id IN " + CLIENTES + ")",
            "DELETE FROM emprestimos WHERE cliente_id IN " + CLIENTES,
            "DELETE FROM contas WHERE cliente_id IN " + CLIENTES,
            "DELETE FROM clientes WHERE email LIKE '%" + DOMINIO + "'");

    private LimpezaBanco() {
    }

    public static void limpar() {
        try (Connection conexao = DriverManager.getConnection(URL, USUARIO, SENHA)){
            conexao.setAutoCommit(false);
            for (String sql : DELETES) {
                try (PreparedStatement comando = conexao.prepareStatement(sql)) {
                    comando.executeUpdate();
                }
            }
            conexao.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao limpar a massa de teste", e);
        }
    }
}
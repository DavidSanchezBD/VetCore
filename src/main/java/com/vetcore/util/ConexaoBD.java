package com.vetcore.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ConexaoBD {
    
    // URL de conexão apontando para a base de dados local 'vetcore_db'
    // Inclui parâmetros recomendados para fuso horário (Timezone) e segurança (SSL)
    private static final String URL = "jdbc:mysql://localhost:3306/vetcore_db?useTimezone=true&serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true";
    
    // Credenciais de acesso do MySQL
    private static final String USER = "root"; 
    private static final String PASS = "David@0711"; 

    public static Connection getConexao() throws SQLException {
        try {
            // Registo explícito do Driver JDBC
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USER, PASS);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver JDBC do MySQL não foi encontrado no classpath.", e);
        }
    }

    public static void fecharConexao(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("Erro ao fechar a conexão com a base de dados: " + e.getMessage());
            }
        }
    }

    public static void fecharStatement(PreparedStatement stmt) {
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                System.err.println("Erro ao fechar o Statement: " + e.getMessage());
            }
        }
    }

    public static void fecharResultSet(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                System.err.println("Erro ao fechar o ResultSet: " + e.getMessage());
            }
        }
    }
}
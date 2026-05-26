package com.vetcore.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import com.vetcore.model.Tutor;
import com.vetcore.util.ConexaoBD;

public class TutorDAO {

    public void inserir(Tutor tutor) {
        String sql = "INSERT INTO tutor (nome, cpf, telefone, email) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = ConexaoBD.getConexao();
            stmt = conn.prepareStatement(sql);
            
            // Trocando as interrogações pelos dados do objeto
            stmt.setString(1, tutor.getNome());
            stmt.setString(2, tutor.getCpf());
            stmt.setString(3, tutor.getTelefone());
            stmt.setString(4, tutor.getEmail());
            
            stmt.executeUpdate(); // Executa o insert no MySQL
            System.out.println("Tutor " + tutor.getNome() + " salvo com sucesso no banco!");

        } catch (SQLException e) {
            System.err.println("Erro ao salvar tutor: " + e.getMessage());
        } finally {
            ConexaoBD.fecharStatement(stmt);
            ConexaoBD.fecharConexao(conn);
        }
    }
}
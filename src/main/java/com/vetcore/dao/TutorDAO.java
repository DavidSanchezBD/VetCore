package com.vetcore.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.vetcore.model.Tutor;
import com.vetcore.util.ConexaoBD;

public class TutorDAO {

    public boolean inserir(Tutor tutor) {
        String sql = "INSERT INTO tutor (nome, cpf, telefone, email) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rsKeys = null;

        try {
            conn = ConexaoBD.getConexao();
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, tutor.getNome());
            stmt.setString(2, tutor.getCpf());
            stmt.setString(3, tutor.getTelefone());
            stmt.setString(4, tutor.getEmail());
            stmt.executeUpdate();

            rsKeys = stmt.getGeneratedKeys();
            if (rsKeys.next()) {
                tutor.setId(rsKeys.getInt(1));
            }
            return true;

        } catch (SQLException e) {
            System.err.println("Erro ao inserir tutor: " + e.getMessage());
            return false;
        } finally {
            ConexaoBD.fecharResultSet(rsKeys);
            ConexaoBD.fecharStatement(stmt);
            ConexaoBD.fecharConexao(conn);
        }
    }

    // UPDATE modificado para buscar e alterar usando o CPF
    public boolean alterar(Tutor tutor) {
        String sql = "UPDATE tutor SET nome = ?, telefone = ?, email = ? WHERE cpf = ?";
        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = ConexaoBD.getConexao();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, tutor.getNome());
            stmt.setString(2, tutor.getTelefone());
            stmt.setString(3, tutor.getEmail());
            stmt.setString(4, tutor.getCpf()); // Usa o CPF como chave de busca

            int linhas = stmt.executeUpdate();
            return linhas > 0;

        } catch (SQLException e) {
            System.err.println("Erro ao alterar tutor: " + e.getMessage());
            return false;
        } finally {
            ConexaoBD.fecharStatement(stmt);
            ConexaoBD.fecharConexao(conn);
        }
    }

    // DELETE modificado para receber a String do CPF
    public boolean excluir(String cpf) {
        String sql = "DELETE FROM tutor WHERE cpf = ?";
        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = ConexaoBD.getConexao();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, cpf);

            int linhas = stmt.executeUpdate();
            return linhas > 0;

        } catch (SQLException e) {
            System.err.println("Erro ao excluir tutor: " + e.getMessage());
            return false;
        } finally {
            ConexaoBD.fecharStatement(stmt);
            ConexaoBD.fecharConexao(conn);
        }
    }

    // READ modificado para buscar pela String do CPF
    public Tutor buscarPorCpf(String cpf) {
        String sql = "SELECT id, nome, cpf, telefone, email FROM tutor WHERE cpf = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = ConexaoBD.getConexao();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, cpf);
            rs = stmt.executeQuery();

            if (rs.next()) {
                return montarTutor(rs);
            }
            return null;

        } catch (SQLException e) {
            System.err.println("Erro ao buscar tutor: " + e.getMessage());
            return null;
        } finally {
            ConexaoBD.fecharResultSet(rs);
            ConexaoBD.fecharStatement(stmt);
            ConexaoBD.fecharConexao(conn);
        }
    }

    public List<Tutor> listar() {
        String sql = "SELECT id, nome, cpf, telefone, email FROM tutor ORDER BY nome";
        List<Tutor> tutores = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = ConexaoBD.getConexao();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                tutores.add(montarTutor(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar tutores: " + e.getMessage());
        } finally {
            ConexaoBD.fecharResultSet(rs);
            ConexaoBD.fecharStatement(stmt);
            ConexaoBD.fecharConexao(conn);
        }
        return tutores;
    }

    private Tutor montarTutor(ResultSet rs) throws SQLException {
        Tutor t = new Tutor();
        t.setId(rs.getInt("id"));
        t.setNome(rs.getString("nome"));
        t.setCpf(rs.getString("cpf"));
        t.setTelefone(rs.getString("telefone"));
        t.setEmail(rs.getString("email"));
        return t;
    }
}
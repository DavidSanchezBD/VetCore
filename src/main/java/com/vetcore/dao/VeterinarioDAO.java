package com.vetcore.dao;

import com.vetcore.model.Veterinario;
import com.vetcore.util.ConexaoBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VeterinarioDAO {

    public boolean inserir(Veterinario vet) {
        String sql = "INSERT INTO veterinario (nome, crmv, especialidade) VALUES (?, ?, ?)";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, vet.getNome());
            stmt.setString(2, vet.getCrmv());
            stmt.setString(3, vet.getEspecialidade());
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next())
                    vet.setId(rs.getInt(1));
            }
            return true;
        } catch (SQLException e) {
            System.err.println("Erro ao inserir veterinário: " + e.getMessage());
            return false;
        }
    }

    public boolean alterar(Veterinario vet) {
        String sql = "UPDATE veterinario SET nome = ?, especialidade = ? WHERE crmv = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, vet.getNome());
            stmt.setString(2, vet.getEspecialidade());
            stmt.setString(3, vet.getCrmv());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao alterar veterinário: " + e.getMessage());
            return false;
        }
    }

    public boolean excluir(String crmv) {
        String sql = "DELETE FROM veterinario WHERE crmv = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, crmv);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao excluir veterinário: " + e.getMessage());
            return false;
        }
    }

    public Veterinario buscarPorCrmv(String crmv) {
        String sql = "SELECT * FROM veterinario WHERE crmv = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, crmv);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Veterinario v = new Veterinario();
                    v.setId(rs.getInt("id"));
                    v.setNome(rs.getString("nome"));
                    v.setCrmv(rs.getString("crmv"));
                    v.setEspecialidade(rs.getString("especialidade"));
                    return v;
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar veterinário: " + e.getMessage());
        }
        return null;
    }

    public List<Veterinario> listar() {
        List<Veterinario> lista = new ArrayList<>();
        String sql = "SELECT * FROM veterinario ORDER BY nome";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Veterinario v = new Veterinario();
                v.setId(rs.getInt("id"));
                v.setNome(rs.getString("nome"));
                v.setCrmv(rs.getString("crmv"));
                v.setEspecialidade(rs.getString("especialidade"));
                lista.add(v);
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar veterinários: " + e.getMessage());
        }
        return lista;
    }
}
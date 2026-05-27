package com.vetcore.dao;

import com.vetcore.model.Consulta;
import com.vetcore.util.ConexaoBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ConsultaDAO {

    public boolean inserir(Consulta consulta) {
        String sql = "INSERT INTO consulta (animal_id, veterinario_id, data_hora, diagnostico, observacoes, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, consulta.getAnimalId());
            stmt.setInt(2, consulta.getVeterinarioId());
            stmt.setTimestamp(3, consulta.getDataHora());
            stmt.setString(4, consulta.getDiagnostico());
            stmt.setString(5, consulta.getObservacoes());
            stmt.setString(6, consulta.getStatus());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean alterarStatus(int idConsulta, String novoStatus) {
        String sql = "UPDATE consulta SET status = ? WHERE id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, novoStatus);
            stmt.setInt(2, idConsulta);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean excluir(int id) {
        String sql = "DELETE FROM consulta WHERE id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public List<Consulta> buscarPorAnimal(int animalId) {
        List<Consulta> consultas = new ArrayList<>();
        String sql = "SELECT c.id, c.data_hora, c.diagnostico, v.nome AS vet_nome, v.crmv AS vet_crmv " +
                "FROM consulta c JOIN veterinario v ON c.veterinario_id = v.id WHERE c.animal_id = ? ORDER BY c.data_hora DESC";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, animalId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Consulta c = new Consulta();
                c.setId(rs.getInt("id"));
                c.setDataHora(rs.getTimestamp("data_hora"));
                c.setDiagnostico(rs.getString("diagnostico"));
                c.setVetNome(rs.getString("vet_nome"));
                c.setVetCrmv(rs.getString("vet_crmv"));
                consultas.add(c);
            }
        } catch (SQLException e) {
        }
        return consultas;
    }
}
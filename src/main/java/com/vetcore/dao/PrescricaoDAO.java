package com.vetcore.dao;

import com.vetcore.model.Prescricao;
import com.vetcore.util.ConexaoBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PrescricaoDAO {

    public boolean inserir(Prescricao prescricao) {
        String sql = "INSERT INTO prescricao (consulta_id, medicamento, posologia, duracao_dias) VALUES (?, ?, ?, ?)";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, prescricao.getConsultaId());
            stmt.setString(2, prescricao.getMedicamento());
            stmt.setString(3, prescricao.getPosologia());
            stmt.setInt(4, prescricao.getDuracaoDias());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean excluir(int id) {
        String sql = "DELETE FROM prescricao WHERE id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public List<Prescricao> buscarPorConsulta(int consultaId) {
        List<Prescricao> prescricoes = new ArrayList<>();
        String sql = "SELECT * FROM prescricao WHERE consulta_id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, consultaId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Prescricao p = new Prescricao();
                p.setId(rs.getInt("id"));
                p.setMedicamento(rs.getString("medicamento"));
                p.setPosologia(rs.getString("posologia"));
                p.setDuracaoDias(rs.getInt("duracao_dias"));
                prescricoes.add(p);
            }
        } catch (SQLException e) {
        }
        return prescricoes;
    }
}
package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.modelo.Prescricao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Prescricoes (medicamentos) de uma consulta. */
public class PrescricaoDAO
{
    public void inserir(Prescricao p) throws SQLException
    {   String sql = "INSERT INTO prescricao (consulta_id, medicamento, posologia, duracao_dias) VALUES (?, ?, ?, ?)";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {   ps.setInt(1, p.getConsultaId());
            ps.setString(2, p.getMedicamento());
            ps.setString(3, p.getPosologia());
            ps.setInt(4, p.getDuracaoDias());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   if (rs.next())
                    p.setId(rs.getInt(1));
            }
        }
    }

    /** Devolve o id da consulta dona da prescricao (0 se nao existir). */
    public int consultaDa(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("SELECT consulta_id FROM prescricao WHERE id = ?"))
        {   ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean excluir(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("DELETE FROM prescricao WHERE id = ?"))
        {   ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}

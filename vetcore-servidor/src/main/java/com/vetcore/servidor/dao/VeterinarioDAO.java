package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.modelo.Veterinario;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** CRUD da tabela veterinario. */
public class VeterinarioDAO
{   private static final String SELECT =
        "SELECT v.*, (SELECT COUNT(*) FROM consulta c WHERE c.veterinario_id = v.id "
      + "AND DATE(c.data_hora) = CURDATE() AND c.status <> 'cancelada') AS hoje FROM veterinario v ";

    public List<Veterinario> listar(String busca) throws SQLException
    {   List<Veterinario> lista = new ArrayList<>();
        String sql = SELECT + "WHERE v.nome LIKE ? OR v.crmv LIKE ? OR v.especialidade LIKE ? ORDER BY v.nome";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   String f = "%" + (busca == null ? "" : busca.trim()) + "%";
            ps.setString(1, f);
            ps.setString(2, f);
            ps.setString(3, f);
            try (ResultSet rs = ps.executeQuery())
            {   while (rs.next())
                    lista.add(monta(rs));
            }
        }
        return lista;
    }

    public Veterinario buscarPorId(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE v.id = ?"))
        {   ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? monta(rs) : null;
            }
        }
    }

    public void inserir(Veterinario v) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO veterinario (nome, crmv, especialidade) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS))
        {   ps.setString(1, v.getNome());
            ps.setString(2, v.getCrmv());
            ps.setString(3, v.getEspecialidade());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   if (rs.next())
                    v.setId(rs.getInt(1));
            }
        }
    }

    public boolean alterar(Veterinario v) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(
                "UPDATE veterinario SET nome = ?, crmv = ?, especialidade = ? WHERE id = ?"))
        {   ps.setString(1, v.getNome());
            ps.setString(2, v.getCrmv());
            ps.setString(3, v.getEspecialidade());
            ps.setInt(4, v.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /** Lanca SQLIntegrityConstraintViolationException se o veterinario tiver consultas. */
    public boolean excluir(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("DELETE FROM veterinario WHERE id = ?"))
        {   ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Veterinario monta(ResultSet rs) throws SQLException
    {   Veterinario v = new Veterinario(rs.getString("nome"), rs.getString("crmv"), rs.getString("especialidade"));
        v.setId(rs.getInt("id"));
        v.setConsultasHoje(rs.getInt("hoje"));
        return v;
    }
}

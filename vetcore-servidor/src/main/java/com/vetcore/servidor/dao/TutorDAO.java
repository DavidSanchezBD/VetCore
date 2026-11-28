package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.modelo.Tutor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** CRUD da tabela tutor (JDBC, aula 10). */
public class TutorDAO
{   private static final String SELECT =
        "SELECT t.id, t.nome, t.cpf, t.telefone, t.email, "
      + "(SELECT COUNT(*) FROM animal a WHERE a.tutor_id = t.id) AS qtd FROM tutor t ";

    public List<Tutor> listar(String busca) throws SQLException
    {   String filtro = "%" + (busca == null ? "" : busca.trim()) + "%";
        String digitos = busca == null ? "" : busca.replaceAll("\\D", "");
        String sql = SELECT + "WHERE t.nome LIKE ? OR t.email LIKE ? OR REPLACE(REPLACE(t.cpf,'.',''),'-','') LIKE ? "
                   + "OR REPLACE(REPLACE(REPLACE(REPLACE(t.telefone,'(',''),')',''),'-',''),' ','') LIKE ? ORDER BY t.nome";
        List<Tutor> lista = new ArrayList<>();
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setString(1, filtro);
            ps.setString(2, filtro);
            ps.setString(3, digitos.isEmpty() ? "\u0000" : "%" + digitos + "%");
            ps.setString(4, digitos.isEmpty() ? "\u0000" : "%" + digitos + "%");
            try (ResultSet rs = ps.executeQuery())
            {   while (rs.next())
                    lista.add(monta(rs));
            }
        }
        return lista;
    }

    public Tutor buscarPorId(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE t.id = ?"))
        {   ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? monta(rs) : null;
            }
        }
    }

    public Tutor buscarPorCpf(String cpf) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE t.cpf = ?"))
        {   ps.setString(1, cpf);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? monta(rs) : null;
            }
        }
    }

    public void inserir(Tutor t) throws SQLException
    {   String sql = "INSERT INTO tutor (nome, cpf, telefone, email) VALUES (?, ?, ?, ?)";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {   ps.setString(1, t.getNome());
            ps.setString(2, t.getCpf());
            ps.setString(3, t.getTelefone());
            ps.setString(4, t.getEmail());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   if (rs.next())
                    t.setId(rs.getInt(1));
            }
        }
    }

    public boolean alterar(Tutor t) throws SQLException
    {   String sql = "UPDATE tutor SET nome = ?, cpf = ?, telefone = ?, email = ? WHERE id = ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setString(1, t.getNome());
            ps.setString(2, t.getCpf());
            ps.setString(3, t.getTelefone());
            ps.setString(4, t.getEmail());
            ps.setInt(5, t.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /** Lanca SQLIntegrityConstraintViolationException se o tutor ainda tiver animais. */
    public boolean excluir(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("DELETE FROM tutor WHERE id = ?"))
        {   ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Tutor monta(ResultSet rs) throws SQLException
    {   Tutor t = new Tutor(rs.getString("nome"), rs.getString("cpf"), rs.getString("telefone"), rs.getString("email"));
        t.setId(rs.getInt("id"));
        t.setQtdAnimais(rs.getInt("qtd"));
        return t;
    }
}

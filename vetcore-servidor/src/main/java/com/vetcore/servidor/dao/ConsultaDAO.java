package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.modelo.Consulta;
import com.vetcore.servidor.modelo.Prescricao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Consultas (agenda e historico clinico). */
public class ConsultaDAO
{   private static final String SELECT =
        "SELECT c.*, a.nome AS animal_nome, a.especie AS animal_especie, t.nome AS tutor_nome, "
      + "t.telefone AS tutor_tel, v.nome AS vet_nome, v.crmv AS vet_crmv "
      + "FROM consulta c JOIN animal a ON a.id = c.animal_id JOIN tutor t ON t.id = a.tutor_id "
      + "JOIN veterinario v ON v.id = c.veterinario_id ";

    /** Filtros opcionais: periodo [de, ate], status, veterinario e animal. */
    public List<Consulta> listar(LocalDate de, LocalDate ate, String status, int vetId, int animalId,
                                 String busca, boolean comPrescricoes, boolean maisRecentesPrimeiro) throws SQLException
    {   StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<Object> valores = new ArrayList<>();
        if (de != null)              { sql.append("AND c.data_hora >= ? ");  valores.add(de.atStartOfDay()); }
        if (ate != null)             { sql.append("AND c.data_hora < ? ");   valores.add(ate.plusDays(1).atStartOfDay()); }
        if (status != null && !status.isBlank()) { sql.append("AND c.status = ? "); valores.add(status); }
        if (vetId > 0)               { sql.append("AND c.veterinario_id = ? "); valores.add(vetId); }
        if (animalId > 0)            { sql.append("AND c.animal_id = ? ");   valores.add(animalId); }
        if (busca != null && !busca.isBlank())
        {   sql.append("AND (a.nome LIKE ? OR t.nome LIKE ? OR v.nome LIKE ?) ");
            String f = "%" + busca.trim() + "%";
            valores.add(f); valores.add(f); valores.add(f);
        }
        sql.append("ORDER BY c.data_hora ").append(maisRecentesPrimeiro ? "DESC" : "ASC").append(" LIMIT 500");

        List<Consulta> lista = new ArrayList<>();
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql.toString()))
        {   for (int i = 0; i < valores.size(); i++)
                ps.setObject(i + 1, valores.get(i));
            try (ResultSet rs = ps.executeQuery())
            {   while (rs.next())
                    lista.add(monta(rs));
            }
            if (comPrescricoes && !lista.isEmpty())
                carregaPrescricoes(c, lista);
        }
        return lista;
    }

    public Consulta buscarPorId(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.id = ?"))
        {   ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery())
            {   if (!rs.next())
                    return null;
                Consulta con = monta(rs);
                List<Consulta> l = new ArrayList<>();
                l.add(con);
                carregaPrescricoes(c, l);
                return con;
            }
        }
    }

    public void inserir(Consulta con) throws SQLException
    {   String sql = "INSERT INTO consulta (animal_id, veterinario_id, data_hora, diagnostico, observacoes, status) VALUES (?,?,?,?,?,?)";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {   ps.setInt(1, con.getAnimalId());
            ps.setInt(2, con.getVeterinarioId());
            ps.setObject(3, con.getDataHora());
            ps.setString(4, con.getDiagnostico());
            ps.setString(5, con.getObservacoes());
            ps.setString(6, con.getStatus());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   if (rs.next())
                    con.setId(rs.getInt(1));
            }
        }
    }

    public boolean alterar(Consulta con) throws SQLException
    {   String sql = "UPDATE consulta SET veterinario_id = ?, data_hora = ?, diagnostico = ?, observacoes = ?, status = ? WHERE id = ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setInt(1, con.getVeterinarioId());
            ps.setObject(2, con.getDataHora());
            ps.setString(3, con.getDiagnostico());
            ps.setString(4, con.getObservacoes());
            ps.setString(5, con.getStatus());
            ps.setInt(6, con.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /** Exclui a consulta e suas prescricoes na mesma transacao. */
    public boolean excluir(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao())
        {   c.setAutoCommit(false);
            try (PreparedStatement p1 = c.prepareStatement("DELETE FROM prescricao WHERE consulta_id = ?");
                 PreparedStatement p2 = c.prepareStatement("DELETE FROM consulta WHERE id = ?"))
            {   p1.setInt(1, id);
                p1.executeUpdate();
                p2.setInt(1, id);
                boolean ok = p2.executeUpdate() > 0;
                c.commit();
                return ok;
            }
            catch (SQLException e)
            {   c.rollback();
                throw e;
            }
        }
    }

    /** true se o veterinario ja tem consulta (nao cancelada) naquele horario. */
    public boolean temConflito(int vetId, LocalDateTime quando, int ignorarId) throws SQLException
    {   String sql = "SELECT COUNT(*) FROM consulta WHERE veterinario_id = ? AND data_hora = ? AND status <> 'cancelada' AND id <> ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setInt(1, vetId);
            ps.setObject(2, quando);
            ps.setInt(3, ignorarId);
            try (ResultSet rs = ps.executeQuery())
            {   rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /** true se o animal ja tem consulta (nao cancelada) naquele horario, com qualquer veterinario. */
    public boolean animalOcupado(int animalId, LocalDateTime quando, int ignorarId) throws SQLException
    {   String sql = "SELECT COUNT(*) FROM consulta WHERE animal_id = ? AND data_hora = ? AND status <> 'cancelada' AND id <> ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setInt(1, animalId);
            ps.setObject(2, quando);
            ps.setInt(3, ignorarId);
            try (ResultSet rs = ps.executeQuery())
            {   rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /** Horarios ja ocupados de um veterinario num dia. */
    public Set<LocalDateTime> ocupados(int vetId, LocalDate dia) throws SQLException
    {   Set<LocalDateTime> set = new HashSet<>();
        String sql = "SELECT data_hora FROM consulta WHERE veterinario_id = ? AND data_hora >= ? AND data_hora < ? AND status <> 'cancelada'";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setInt(1, vetId);
            ps.setObject(2, dia.atStartOfDay());
            ps.setObject(3, dia.plusDays(1).atStartOfDay());
            try (ResultSet rs = ps.executeQuery())
            {   while (rs.next())
                    set.add(rs.getObject(1, LocalDateTime.class));
            }
        }
        return set;
    }

    // ------------------------------------------------------------ auxiliares
    private void carregaPrescricoes(Connection c, List<Consulta> consultas) throws SQLException
    {   Map<Integer, Consulta> porId = new HashMap<>();
        StringBuilder in = new StringBuilder();
        for (Consulta con : consultas)
        {   porId.put(con.getId(), con);
            in.append(in.length() == 0 ? "" : ",").append(con.getId());   // ids inteiros do proprio banco
        }
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM prescricao WHERE consulta_id IN (" + in + ") ORDER BY id"))
        {   while (rs.next())
            {   Prescricao p = new Prescricao(rs.getInt("consulta_id"), rs.getString("medicamento"),
                                              rs.getString("posologia"), rs.getInt("duracao_dias"));
                p.setId(rs.getInt("id"));
                Consulta dona = porId.get(p.getConsultaId());
                if (dona != null)
                    dona.getPrescricoes().add(p);
            }
        }
    }

    private Consulta monta(ResultSet rs) throws SQLException
    {   Consulta c = new Consulta();
        c.setId(rs.getInt("id"));
        c.setAnimalId(rs.getInt("animal_id"));
        c.setVeterinarioId(rs.getInt("veterinario_id"));
        c.setDataHora(rs.getObject("data_hora", LocalDateTime.class));
        c.setDiagnostico(rs.getString("diagnostico"));
        c.setObservacoes(rs.getString("observacoes"));
        c.setStatus(rs.getString("status"));
        c.setAnimalNome(rs.getString("animal_nome"));
        c.setAnimalEspecie(rs.getString("animal_especie"));
        c.setTutorNome(rs.getString("tutor_nome"));
        c.setTutorTelefone(rs.getString("tutor_tel"));
        c.setVetNome(rs.getString("vet_nome"));
        c.setVetCrmv(rs.getString("vet_crmv"));
        return c;
    }
}

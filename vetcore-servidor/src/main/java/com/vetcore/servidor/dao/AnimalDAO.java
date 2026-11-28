package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.modelo.Animal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** CRUD da tabela animal, com JOIN no tutor e na ultima consulta. */
public class AnimalDAO
{   private static final String SELECT =
        "SELECT a.*, t.nome AS tutor_nome, t.telefone AS tutor_tel, "
      + "(SELECT MAX(DATE(c.data_hora)) FROM consulta c WHERE c.animal_id = a.id AND c.status = 'realizada') AS ultima "
      + "FROM animal a JOIN tutor t ON t.id = a.tutor_id ";

    public List<Animal> listar(String busca, String especie, int tutorId) throws SQLException
    {   StringBuilder sql = new StringBuilder(SELECT).append("WHERE (a.nome LIKE ? OR a.raca LIKE ? OR t.nome LIKE ?) ");
        if (especie != null && !especie.isBlank())
            sql.append("AND a.especie = ? ");
        if (tutorId > 0)
            sql.append("AND a.tutor_id = ? ");
        sql.append("ORDER BY a.nome");
        List<Animal> lista = new ArrayList<>();
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql.toString()))
        {   String f = "%" + (busca == null ? "" : busca.trim()) + "%";
            int i = 1;
            ps.setString(i++, f);
            ps.setString(i++, f);
            ps.setString(i++, f);
            if (especie != null && !especie.isBlank())
                ps.setString(i++, especie);
            if (tutorId > 0)
                ps.setInt(i, tutorId);
            try (ResultSet rs = ps.executeQuery())
            {   while (rs.next())
                    lista.add(monta(rs));
            }
        }
        return lista;
    }

    public Animal buscarPorId(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE a.id = ?"))
        {   ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? monta(rs) : null;
            }
        }
    }

    public List<String> especies() throws SQLException
    {   List<String> lista = new ArrayList<>();
        try (Connection c = ConexaoBD.getConexao(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT DISTINCT especie FROM animal ORDER BY especie"))
        {   while (rs.next())
                lista.add(rs.getString(1));
        }
        return lista;
    }

    public void inserir(Animal a) throws SQLException
    {   String sql = "INSERT INTO animal (nome, especie, raca, peso, data_nascimento, tutor_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {   preenche(ps, a);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   if (rs.next())
                    a.setId(rs.getInt(1));
            }
        }
    }

    public boolean alterar(Animal a) throws SQLException
    {   String sql = "UPDATE animal SET nome = ?, especie = ?, raca = ?, peso = ?, data_nascimento = ?, tutor_id = ? WHERE id = ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   preenche(ps, a);
            ps.setInt(7, a.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Exclui o animal e todo o historico (prescricoes -> consultas -> animal)
     * numa TRANSACAO: ou apaga tudo, ou nao apaga nada (commit/rollback).
     */
    public boolean excluir(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao())
        {   c.setAutoCommit(false);
            try (PreparedStatement p1 = c.prepareStatement(
                     "DELETE p FROM prescricao p JOIN consulta c ON c.id = p.consulta_id WHERE c.animal_id = ?");
                 PreparedStatement p2 = c.prepareStatement("DELETE FROM consulta WHERE animal_id = ?");
                 PreparedStatement p3 = c.prepareStatement("DELETE FROM animal WHERE id = ?"))
            {   p1.setInt(1, id);
                p1.executeUpdate();
                p2.setInt(1, id);
                p2.executeUpdate();
                p3.setInt(1, id);
                boolean ok = p3.executeUpdate() > 0;
                c.commit();
                return ok;
            }
            catch (SQLException e)
            {   c.rollback();
                throw e;
            }
        }
    }

    private void preenche(PreparedStatement ps, Animal a) throws SQLException
    {   ps.setString(1, a.getNome());
        ps.setString(2, a.getEspecie());
        ps.setString(3, a.getRaca());
        ps.setDouble(4, a.getPeso());
        if (a.getDataNascimento() == null)
            ps.setNull(5, Types.DATE);
        else
            ps.setDate(5, Date.valueOf(a.getDataNascimento()));
        ps.setInt(6, a.getTutorId());
    }

    private Animal monta(ResultSet rs) throws SQLException
    {   Animal a = new Animal();
        a.setId(rs.getInt("id"));
        a.setNome(rs.getString("nome"));
        a.setEspecie(rs.getString("especie"));
        a.setRaca(rs.getString("raca"));
        a.setPeso(rs.getDouble("peso"));
        Date nasc = rs.getDate("data_nascimento");
        a.setDataNascimento(nasc == null ? null : nasc.toLocalDate());
        a.setTutorId(rs.getInt("tutor_id"));
        a.setTutorNome(rs.getString("tutor_nome"));
        a.setTutorTelefone(rs.getString("tutor_tel"));
        Date ult = rs.getDate("ultima");
        a.setUltimaConsulta(ult == null ? null : ult.toLocalDate());
        return a;
    }

    /** Usado pelo painel: animais que fazem aniversario nos proximos dias. */
    public List<Animal> aniversariantes(int dias) throws SQLException
    {   List<Animal> todos = listar("", null, 0);
        List<Animal> saida = new ArrayList<>();
        LocalDate hoje = LocalDate.now();
        for (Animal a : todos)
            if (a.getDataNascimento() != null
                && com.vetcore.servidor.util.Datas.diasAteAniversario(a.getDataNascimento(), hoje) <= dias)
                saida.add(a);
        saida.sort((x, y) -> Long.compare(
            com.vetcore.servidor.util.Datas.diasAteAniversario(x.getDataNascimento(), hoje),
            com.vetcore.servidor.util.Datas.diasAteAniversario(y.getDataNascimento(), hoje)));
        return saida;
    }
}

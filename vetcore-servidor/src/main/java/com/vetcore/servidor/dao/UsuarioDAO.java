package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.modelo.Usuario;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Usuarios do sistema, senhas (hash) e controle de tentativas de login. */
public class UsuarioDAO
{
    public Usuario buscarPorLogin(String login) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("SELECT * FROM usuario WHERE login = ?"))
        {   ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? monta(rs) : null;
            }
        }
    }

    public Usuario buscarPorId(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("SELECT * FROM usuario WHERE id = ?"))
        {   ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? monta(rs) : null;
            }
        }
    }

    public List<Usuario> listar() throws SQLException
    {   List<Usuario> lista = new ArrayList<>();
        try (Connection c = ConexaoBD.getConexao(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM usuario ORDER BY nome"))
        {   while (rs.next())
                lista.add(monta(rs));
        }
        return lista;
    }

    public int contaAdminsAtivos() throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM usuario WHERE perfil = 'ADMIN' AND ativo = 1"))
        {   rs.next();
            return rs.getInt(1);
        }
    }

    public void inserir(Usuario u) throws SQLException
    {   String sql = "INSERT INTO usuario (nome, login, senha_hash, perfil, veterinario_id, ativo, senha_alterada_em) VALUES (?,?,?,?,?,?,?)";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {   ps.setString(1, u.getNome());
            ps.setString(2, u.getLogin());
            ps.setString(3, u.getSenhaHash());
            ps.setString(4, u.getPerfil().name());
            setVet(ps, 5, u.getVeterinarioId());
            ps.setBoolean(6, u.isAtivo());
            ps.setObject(7, LocalDateTime.now().withNano(0));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   if (rs.next())
                    u.setId(rs.getInt(1));
            }
        }
    }

    /** Altera dados cadastrais (nao mexe na senha). */
    public boolean alterar(Usuario u) throws SQLException
    {   String sql = "UPDATE usuario SET nome = ?, login = ?, perfil = ?, veterinario_id = ?, ativo = ? WHERE id = ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setString(1, u.getNome());
            ps.setString(2, u.getLogin());
            ps.setString(3, u.getPerfil().name());
            setVet(ps, 4, u.getVeterinarioId());
            ps.setBoolean(5, u.isAtivo());
            ps.setInt(6, u.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public void alterarSenha(int id, String novoHash) throws SQLException
    {   String sql = "UPDATE usuario SET senha_hash = ?, senha_alterada_em = ?, tentativas_falhas = 0, bloqueado_ate = NULL WHERE id = ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setString(1, novoHash);
            ps.setObject(2, LocalDateTime.now().withNano(0));
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void registrarFalha(int id, int tentativas, LocalDateTime bloqueadoAte) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(
                "UPDATE usuario SET tentativas_falhas = ?, bloqueado_ate = ? WHERE id = ?"))
        {   ps.setInt(1, tentativas);
            ps.setObject(2, bloqueadoAte);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void registrarAcesso(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(
                "UPDATE usuario SET tentativas_falhas = 0, bloqueado_ate = NULL, ultimo_acesso = ? WHERE id = ?"))
        {   ps.setObject(1, LocalDateTime.now().withNano(0));
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public boolean excluir(int id) throws SQLException
    {   try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement("DELETE FROM usuario WHERE id = ?"))
        {   ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private void setVet(PreparedStatement ps, int i, Integer vetId) throws SQLException
    {   if (vetId == null || vetId <= 0)
            ps.setNull(i, Types.INTEGER);
        else
            ps.setInt(i, vetId);
    }

    private Usuario monta(ResultSet rs) throws SQLException
    {   Usuario u = new Usuario();
        u.setId(rs.getInt("id"));
        u.setNome(rs.getString("nome"));
        u.setLogin(rs.getString("login"));
        u.setSenhaHash(rs.getString("senha_hash"));
        u.setPerfil(Usuario.Perfil.valueOf(rs.getString("perfil")));
        int vet = rs.getInt("veterinario_id");
        u.setVeterinarioId(rs.wasNull() ? null : vet);
        u.setAtivo(rs.getBoolean("ativo"));
        u.setTentativasFalhas(rs.getInt("tentativas_falhas"));
        u.setBloqueadoAte(rs.getObject("bloqueado_ate", LocalDateTime.class));
        u.setUltimoAcesso(rs.getObject("ultimo_acesso", LocalDateTime.class));
        u.setSenhaAlteradaEm(rs.getObject("senha_alterada_em", LocalDateTime.class));
        u.setCriadoEm(rs.getObject("criado_em", LocalDateTime.class));
        return u;
    }
}

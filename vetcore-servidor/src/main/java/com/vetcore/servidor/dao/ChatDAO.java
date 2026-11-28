package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.util.Datas;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

/** Mensagens do chat da equipe (o "batepapo" da aula 23, agora salvo no MySQL). */
public class ChatDAO
{
    public List<LinkedHashMap<String, Object>> ultimas(int quantidade) throws SQLException
    {   List<LinkedHashMap<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT m.id, m.texto, m.enviada_em, u.id AS uid, u.nome, u.perfil FROM mensagem_chat m "
                   + "JOIN usuario u ON u.id = m.usuario_id ORDER BY m.id DESC LIMIT ?";
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql))
        {   ps.setInt(1, quantidade);
            try (ResultSet rs = ps.executeQuery())
            {   while (rs.next())
                    lista.add(monta(rs.getInt("id"), rs.getInt("uid"), rs.getString("nome"), rs.getString("perfil"),
                                    rs.getString("texto"), rs.getObject("enviada_em", LocalDateTime.class)));
            }
        }
        Collections.reverse(lista);      // mais antigas primeiro
        return lista;
    }

    public LinkedHashMap<String, Object> inserir(int usuarioId, String nome, String perfil, String texto) throws SQLException
    {   LocalDateTime agora = LocalDateTime.now().withNano(0);
        try (Connection c = ConexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO mensagem_chat (usuario_id, texto, enviada_em) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS))
        {   ps.setInt(1, usuarioId);
            ps.setString(2, texto);
            ps.setObject(3, agora);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   rs.next();
                return monta(rs.getInt(1), usuarioId, nome, perfil, texto, agora);
            }
        }
    }

    private LinkedHashMap<String, Object> monta(int id, int uid, String nome, String perfil, String texto, LocalDateTime quando)
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("usuarioId", uid);
        m.put("nome", nome);
        m.put("perfil", perfil);
        m.put("texto", texto);
        m.put("enviadaEm", quando == null ? null : quando.format(Datas.LOG).replace(' ', 'T'));
        return m;
    }
}

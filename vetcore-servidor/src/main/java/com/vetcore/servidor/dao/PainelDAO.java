package com.vetcore.servidor.dao;

import com.vetcore.servidor.bd.ConexaoBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Numeros e series do painel inicial (dashboard). */
public class PainelDAO
{
    private int numero(Connection c, String sql, Object... p) throws SQLException
    {   try (PreparedStatement ps = c.prepareStatement(sql))
        {   for (int i = 0; i < p.length; i++)
                ps.setObject(i + 1, p[i]);
            try (ResultSet rs = ps.executeQuery())
            {   rs.next();
                return rs.getInt(1);
            }
        }
    }

    public LinkedHashMap<String, Object> resumo() throws SQLException
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        LocalDate hoje = LocalDate.now();
        try (Connection c = ConexaoBD.getConexao())
        {   m.put("tutores", numero(c, "SELECT COUNT(*) FROM tutor"));
            m.put("animais", numero(c, "SELECT COUNT(*) FROM animal"));
            m.put("veterinarios", numero(c, "SELECT COUNT(*) FROM veterinario"));
            m.put("consultasHoje", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status <> 'cancelada'",
                                          hoje.atStartOfDay(), hoje.plusDays(1).atStartOfDay()));
            m.put("pendentesHoje", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status = 'agendada'",
                                          hoje.atStartOfDay(), hoje.plusDays(1).atStartOfDay()));
            m.put("proximos7", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status = 'agendada'",
                                      hoje.atStartOfDay(), hoje.plusDays(8).atStartOfDay()));
            m.put("realizadasMes", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status = 'realizada'",
                                          hoje.withDayOfMonth(1).atStartOfDay(), hoje.plusDays(1).atStartOfDay()));
            m.put("realizadasMesAnterior", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status = 'realizada'",
                                          hoje.withDayOfMonth(1).minusMonths(1).atStartOfDay(), hoje.minusMonths(1).plusDays(1).atStartOfDay()));
            m.put("canceladas30", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND status = 'cancelada'",
                                         hoje.minusDays(30).atStartOfDay()));

            // consultas por dia nos proximos 7 dias (barras)
            ArrayList<Object> semana = new ArrayList<>();
            for (int i = 0; i < 7; i++)
            {   LocalDate d = hoje.plusDays(i);
                LinkedHashMap<String, Object> dia = new LinkedHashMap<>();
                dia.put("data", d.toString());
                dia.put("total", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status <> 'cancelada'",
                                        d.atStartOfDay(), d.plusDays(1).atStartOfDay()));
                semana.add(dia);
            }
            m.put("semana", semana);

            // atendimentos realizados nos ultimos 6 meses (linha)
            ArrayList<Object> meses = new ArrayList<>();
            YearMonth atual = YearMonth.from(hoje);
            for (int i = 5; i >= 0; i--)
            {   YearMonth ym = atual.minusMonths(i);
                LinkedHashMap<String, Object> mes = new LinkedHashMap<>();
                mes.put("mes", ym.toString());
                mes.put("total", numero(c, "SELECT COUNT(*) FROM consulta WHERE data_hora >= ? AND data_hora < ? AND status = 'realizada'",
                                        ym.atDay(1).atStartOfDay(), ym.plusMonths(1).atDay(1).atStartOfDay()));
                meses.add(mes);
            }
            m.put("meses", meses);

            // pacientes por especie (rosca)
            ArrayList<Object> especies = new ArrayList<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT especie, COUNT(*) FROM animal GROUP BY especie ORDER BY COUNT(*) DESC"))
            {   while (rs.next())
                {   Map<String, Object> e = new LinkedHashMap<>();
                    e.put("especie", rs.getString(1));
                    e.put("total", rs.getInt(2));
                    especies.add(e);
                }
            }
            m.put("especies", especies);
        }
        return m;
    }
}

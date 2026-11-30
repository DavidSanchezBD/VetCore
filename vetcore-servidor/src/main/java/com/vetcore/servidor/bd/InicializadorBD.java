package com.vetcore.servidor.bd;

import com.vetcore.servidor.seguranca.Senhas;
import com.vetcore.servidor.util.Validadores;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Consumer;

/**
 * Prepara o banco na primeira execucao:
 *  1. le o ARQUIVO TEXTO db/schema.sql (Scanner com delimitador ";") e executa cada comando;
 *  2. se nao existir nenhum usuario, cria o administrador;
 *  3. se o banco estiver vazio, cadastra dados de demonstracao com datas relativas a hoje
 *     (assim o painel sempre tem consultas "de hoje" para mostrar na apresentacao).
 */
public final class InicializadorBD
{   public static final String ADMIN_LOGIN = "admin";
    public static final String ADMIN_SENHA_INICIAL = "Admin@2026";
    public static final String DEMO_SENHA = "Vet@2026";

    private InicializadorBD() { }

    public static void preparar(Consumer<String> log) throws SQLException, IOException
    {   try (Connection c = ConexaoBD.getConexao())
        {   executarSchema(c);
            if (conta(c, "usuario") == 0)
            {   boolean vazio = conta(c, "tutor") == 0 && conta(c, "veterinario") == 0;
                if (vazio)
                {   demonstracao(c);
                    log.accept("Banco vazio: dados de demonstracao cadastrados.");
                }
                criaUsuario(c, "Administrador", ADMIN_LOGIN, ADMIN_SENHA_INICIAL, "ADMIN", null);
                // a senha nunca vai para o log (o arquivo de auditoria pode ser lido por outras pessoas)
                log.accept("Usuario inicial criado: " + ADMIN_LOGIN + " (senha inicial no README; troque no primeiro acesso)");
                if (vazio)
                {   criaUsuario(c, "Mateus Ohira", "mateus", DEMO_SENHA, "RECEPCAO", null);
                    criaUsuario(c, "Dr. Kauã Ortega", "kaua", DEMO_SENHA, "VETERINARIO", idVet(c, "CRMV-SP 12345"));
                    criaUsuario(c, "Dr. David Sanchez", "david", DEMO_SENHA, "VETERINARIO", idVet(c, "CRMV-SP 23456"));
                    chat(c);
                    log.accept("Usuarios de demonstracao criados: kaua, david, mateus");
                }
            }
        }
    }

    // ----------------------------------------------------------------- schema
    private static void executarSchema(Connection c) throws SQLException, IOException
    {   try (InputStream in = InicializadorBD.class.getResourceAsStream("/db/schema.sql"))
        {   if (in == null)
                throw new IOException("schema.sql nao encontrado no jar");
            try (Scanner sc = new Scanner(in, StandardCharsets.UTF_8).useDelimiter(";");
                 Statement st = c.createStatement())
            {   while (sc.hasNext())
                {   String cmd = removeComentarios(sc.next()).trim();
                    if (!cmd.isEmpty())
                        st.execute(cmd);
                }
            }
        }
    }

    private static String removeComentarios(String bloco)
    {   StringBuilder sb = new StringBuilder();
        for (String linha : bloco.split("\\R"))
            if (!linha.trim().startsWith("--"))
                sb.append(linha).append('\n');
        return sb.toString();
    }

    private static int conta(Connection c, String tabela) throws SQLException
    {   try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabela))
        {   rs.next();
            return rs.getInt(1);
        }
    }

    private static Integer idVet(Connection c, String crmv) throws SQLException
    {   try (PreparedStatement ps = c.prepareStatement("SELECT id FROM veterinario WHERE crmv = ?"))
        {   ps.setString(1, crmv);
            try (ResultSet rs = ps.executeQuery())
            {   return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static void criaUsuario(Connection c, String nome, String login, String senha, String perfil, Integer vetId) throws SQLException
    {   try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO usuario (nome, login, senha_hash, perfil, veterinario_id, senha_alterada_em) VALUES (?,?,?,?,?,?)"))
        {   ps.setString(1, nome);
            ps.setString(2, login);
            ps.setString(3, Senhas.gerarHash(senha.toCharArray()));
            ps.setString(4, perfil);
            if (vetId == null) ps.setNull(5, java.sql.Types.INTEGER); else ps.setInt(5, vetId);
            ps.setObject(6, LocalDateTime.now().withNano(0));
            ps.executeUpdate();
        }
    }

    // ----------------------------------------------------------- demonstracao
    private static int insere(Connection c, String sql, Object... valores) throws SQLException
    {   try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {   for (int i = 0; i < valores.length; i++)
                ps.setObject(i + 1, valores[i]);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys())
            {   rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void demonstracao(Connection c) throws SQLException
    {   String sqlVet = "INSERT INTO veterinario (nome, crmv, especialidade) VALUES (?,?,?)";
        int[] vets =
        {   insere(c, sqlVet, "Dr. Kauã Ortega", "CRMV-SP 12345", "Clínica geral"),
            insere(c, sqlVet, "Dr. David Sanchez", "CRMV-SP 23456", "Cirurgia"),
            insere(c, sqlVet, "Dra. Beatriz Souza", "CRMV-SP 34567", "Dermatologia"),
            insere(c, sqlVet, "Dr. Tiago Mendes", "CRMV-SP 45678", "Felinos")
        };

        String sqlTutor = "INSERT INTO tutor (nome, cpf, telefone, email) VALUES (?,?,?,?)";
        Object[][] tutores =
        {   { "Carla Mendonça", "529982247", "(11) 98123-4567", "carla.mendonca@email.com" },
            { "João Pedro Alves", "111444777", "(11) 97654-3210", "joao.alves@email.com" },
            { "Fernanda Rocha", "390533447", "(11) 99876-1122", "fernanda.rocha@email.com" },
            { "Lucas Martins", "248438034", "(11) 96543-8877", "lucas.martins@email.com" },
            { "Patrícia Nogueira", "713522698", "(11) 95432-1098", "patricia.n@email.com" },
            { "Rodrigo Fernandes", "862147630", "(11) 94321-6655", "rodrigo.f@email.com" },
            { "Juliana Castro", "457123986", "(11) 93210-4433", "ju.castro@email.com" },
            { "Marcos Oliveira", "605918273", "(11) 92109-7788", "marcos.oliveira@email.com" }
        };
        int[] t = new int[tutores.length];
        for (int i = 0; i < tutores.length; i++)
            t[i] = insere(c, sqlTutor, tutores[i][0], Validadores.formataCpf(Validadores.cpfComDigitos((String) tutores[i][1])),
                          tutores[i][2], tutores[i][3]);

        LocalDate hoje = LocalDate.now();
        String sqlAnimal = "INSERT INTO animal (nome, especie, raca, peso, data_nascimento, tutor_id) VALUES (?,?,?,?,?,?)";
        Object[][] animais =
        {   { "Thor", "Cachorro", "Golden Retriever", 32.5, hoje.minusYears(4).minusMonths(2), t[0] },
            { "Luna", "Gato", "Siamês", 4.2, hoje.minusYears(2).minusMonths(7), t[0] },
            { "Mel", "Cachorro", "Shih Tzu", 6.1, hoje.minusYears(6).plusDays(3), t[1] },
            { "Simba", "Gato", "Maine Coon", 7.8, hoje.minusYears(3).minusMonths(1), t[2] },
            { "Pipoca", "Coelho", "Mini Lop", 1.6, hoje.minusYears(1).minusMonths(4), t[2] },
            { "Bob", "Cachorro", "Vira-lata", 18.0, hoje.minusYears(8).minusDays(10), t[3] },
            { "Kiwi", "Ave", "Calopsita", 0.09, hoje.minusYears(2).plusDays(12), t[4] },
            { "Nina", "Cachorro", "Border Collie", 19.3, hoje.minusYears(3).minusMonths(5), t[4] },
            { "Fred", "Gato", "Persa", 4.9, hoje.minusYears(9).minusMonths(3), t[5] },
            { "Amora", "Cachorro", "Dachshund", 8.4, hoje.minusYears(5).plusDays(20), t[6] },
            { "Zeus", "Cachorro", "Pastor Alemão", 36.7, hoje.minusYears(7).minusMonths(8), t[7] },
            { "Mia", "Gato", "SRD", 3.7, hoje.minusMonths(10), t[7] }
        };
        int[] a = new int[animais.length];
        for (int i = 0; i < animais.length; i++)
            a[i] = insere(c, sqlAnimal, animais[i]);

        // consultas: dias relativos a hoje, sempre em dia/horario valido
        String[][] diagnosticos =
        {   { "Otite externa leve no ouvido esquerdo", "Limpeza feita na clínica. Retorno em 15 dias." },
            { "Vacinação anual V10 e antirrábica", "Animal saudável, sem reações." },
            { "Dermatite alérgica por pulgas", "Orientado controle ambiental de pulgas." },
            { "Check-up geral, exames de sangue normais", "Manter ração atual." },
            { "Gastroenterite leve", "Dieta leve por 3 dias e hidratação." },
            { "Tártaro moderado", "Indicada limpeza dentária com sedação." },
            { "Pós-operatório de castração", "Pontos em ótimo estado." }
        };
        String[][] remedios =
        {   { "Otovet (gotas)", "4 gotas no ouvido, 2x ao dia", "10" },
            { "Bravecto 20-40 kg", "1 comprimido via oral", "1" },
            { "Apoquel 5,4 mg", "1 comprimido a cada 12 h", "14" },
            { "Probiótico Organew", "1 sachê ao dia, misturado na ração", "7" },
            { "Meloxicam 0,5 mg", "1 comprimido ao dia após a refeição", "5" }
        };
        String sqlCons = "INSERT INTO consulta (animal_id, veterinario_id, data_hora, diagnostico, observacoes, status) VALUES (?,?,?,?,?,?)";
        String sqlPresc = "INSERT INTO prescricao (consulta_id, medicamento, posologia, duracao_dias) VALUES (?,?,?,?)";

        // historico dos ultimos 6 meses, ficando mais movimentado perto de hoje
        List<Integer> diasPassados = new ArrayList<>();
        for (int d = -175; d < 0; d += (d < -90 ? 9 : d < -30 ? 5 : 3))
            diasPassados.add(d);
        int k = 0;
        for (int d : diasPassados)
        {   LocalDateTime quando = diaUtil(hoje.plusDays(d)).atTime(LocalTime.of(9 + (k % 7), (k % 2) * 30));
            boolean cancelada = k % 6 == 5;
            String[] diag = diagnosticos[k % diagnosticos.length];
            int id = insere(c, sqlCons, a[k % a.length], vets[k % vets.length], quando,
                            cancelada ? null : diag[0], cancelada ? "Tutor desmarcou por telefone." : diag[1],
                            cancelada ? "cancelada" : "realizada");
            if (!cancelada && k % 2 == 0)
            {   String[] r = remedios[k % remedios.length];
                insere(c, sqlPresc, id, r[0], r[1], Integer.parseInt(r[2]));
                if (k % 4 == 0)
                {   String[] r2 = remedios[(k + 2) % remedios.length];
                    insere(c, sqlPresc, id, r2[0], r2[1], Integer.parseInt(r2[2]));
                }
            }
            k++;
        }

        // agenda de hoje (se a clinica abre hoje) e dos proximos dias
        List<LocalDateTime> futuras = new ArrayList<>();
        LocalDateTime agora = LocalDateTime.now();
        LocalDate dia = hoje;
        while (futuras.size() < 14)
        {   if (dia.getDayOfWeek() != DayOfWeek.SUNDAY)
            {   int[] horas = dia.getDayOfWeek() == DayOfWeek.SATURDAY ? new int[] { 9, 10 } : new int[] { 9, 11, 14, 16 };
                for (int h : horas)
                {   LocalDateTime q = dia.atTime(h, futuras.size() % 2 == 0 ? 0 : 30);
                    if (q.isAfter(agora) && futuras.size() < 14)
                        futuras.add(q);
                }
            }
            dia = dia.plusDays(1);
        }
        String[] motivos = { "Retorno", "Vacina V10", "Consulta de rotina", "Coceira e queda de pelo",
                             "Avaliação pré-cirúrgica", "Vômitos há 2 dias", "Check-up anual" };
        for (int i = 0; i < futuras.size(); i++)
            insere(c, sqlCons, a[(i * 5 + 3) % a.length], vets[i % vets.length], futuras.get(i), null,
                   motivos[i % motivos.length], "agendada");
    }

    private static LocalDate diaUtil(LocalDate d)
    {   while (d.getDayOfWeek() == DayOfWeek.SUNDAY || d.getDayOfWeek() == DayOfWeek.SATURDAY)
            d = d.minusDays(1);
        return d;
    }

    private static void chat(Connection c) throws SQLException
    {   LocalDateTime agora = LocalDateTime.now().withNano(0);
        String sql = "INSERT INTO mensagem_chat (usuario_id, texto, enviada_em) VALUES ((SELECT id FROM usuario WHERE login = ?), ?, ?)";
        insere(c, sql, "mateus", "Bom dia, equipe! A agenda de hoje já está no sistema.", agora.minusHours(3));
        insere(c, sql, "kaua", "Valeu, Mateus! O Thor vem para retorno, deixem a sala 2 pronta.", agora.minusHours(2).minusMinutes(40));
        insere(c, sql, "david", "Chegou o lote novo de vacinas V10, já conferi a validade.", agora.minusHours(1));
    }
}

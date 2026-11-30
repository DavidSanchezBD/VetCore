package com.vetcore.servidor.servico;

import com.vetcore.comum.Mensagem;
import com.vetcore.servidor.Idioma;
import com.vetcore.servidor.modelo.Animal;
import com.vetcore.servidor.modelo.Consulta;
import com.vetcore.servidor.modelo.Prescricao;
import com.vetcore.servidor.modelo.Tutor;
import com.vetcore.servidor.rede.Sessao;
import com.vetcore.servidor.util.Datas;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Relatorios em TEXTO PURO montados com java.util.Formatter (aula 16)
 * e internacionalizados nos 5 idiomas com Locale + ResourceBundle (aula 15).
 * O cliente envia o idioma ativo e grava o arquivo .txt na maquina do usuario.
 */
final class Relatorios
{   private static final String BUNDLE = "i18n.relatorios";
    private static final String LINHA = "=".repeat(72);
    private static final String TRACO = "-".repeat(72);

    private Relatorios() { }

    static Locale resolveLocale(String codigo)
    {   if (codigo != null && !codigo.isBlank())
            for (Locale l : Idioma.SUPORTADOS)
                if (l.toString().equalsIgnoreCase(codigo) || l.toLanguageTag().equalsIgnoreCase(codigo))
                    return l;
        return Idioma.getIdioma();
    }

    private static ResourceBundle bundle(Locale l)
    {   return ResourceBundle.getBundle(BUNDLE, l,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }

    private static String txt(ResourceBundle b, Locale l, String chave, Object... args)
    {   String padrao;
        try
        {   padrao = b.getString(chave);
        }
        catch (MissingResourceException e)
        {   return chave;
        }
        if (args.length == 0)
            return padrao;
        return new MessageFormat(padrao.replace("'", "''"), l).format(args);
    }

    static Object gerar(String tipo, Mensagem r, Sessao s, Despachante d) throws SQLException
    {   Locale loc = resolveLocale(r.param("idioma"));
        ResourceBundle b = bundle(loc);
        StringBuilder sb = new StringBuilder();
        String nome;
        try (Formatter f = new Formatter(sb, loc))
        {   switch (tipo)
            {   case "agenda":
                {   LocalDate dia = r.param("data").isEmpty() ? LocalDate.now() : Datas.data(r.param("data"));
                    nome = "agenda-" + dia + ".txt";
                    cabecalho(f, b, loc, txt(b, loc, "rel.agenda.titulo", Datas.dataPorExtenso(dia, loc)), s);
                    List<Consulta> lista = d.consultas().listar(dia, dia, null, 0, 0, null, false, false);
                    f.format("%-6s %-12s %-18s %-22s %-10s%n",
                             txt(b, loc, "rel.agenda.col.hora"), txt(b, loc, "rel.agenda.col.paciente"),
                             txt(b, loc, "rel.agenda.col.tutor"), txt(b, loc, "rel.agenda.col.vet"),
                             txt(b, loc, "rel.agenda.col.status"));
                    f.format("%s%n", TRACO);
                    for (Consulta c : lista)
                        f.format("%-6s %-12s %-18s %-22s %-10s%n", c.getDataHora().toLocalTime(), corta(c.getAnimalNome(), 12),
                                 corta(c.getTutorNome(), 18), corta(c.getVetNome(), 22),
                                 corta(txt(b, loc, "rel.status." + c.getStatus()), 10));
                    f.format("%s%n%s%n", TRACO, txt(b, loc, "rel.agenda.total", lista.size()));
                    break;
                }
                case "tutores":
                {   nome = "tutores-" + LocalDate.now() + ".txt";
                    cabecalho(f, b, loc, txt(b, loc, "rel.tutores.titulo"), s);
                    List<Tutor> lista = d.tutores().listar("");
                    f.format("%-28s %-15s %-16s %-7s %s%n",
                             txt(b, loc, "rel.tutores.col.nome"), txt(b, loc, "rel.tutores.col.cpf"),
                             txt(b, loc, "rel.tutores.col.telefone"), txt(b, loc, "rel.tutores.col.animais"),
                             txt(b, loc, "rel.tutores.col.email"));
                    f.format("%s%n", TRACO);
                    for (Tutor t : lista)
                        f.format("%-28s %-15s %-16s %-7d %s%n", corta(t.getNome(), 28), t.getCpf(), nulo(t.getTelefone()),
                                 t.getQtdAnimais(), nulo(t.getEmail()));
                    f.format("%s%n%s%n", TRACO, txt(b, loc, "rel.tutores.total", lista.size()));
                    break;
                }
                case "prontuario":
                {   int id = Despachante.inteiro(r, "id");
                    Animal a = d.animais().buscarPorId(id);
                    if (a == null)
                        throw new ErroNegocio("erro.naoEncontrado");
                    nome = "prontuario-" + a.getNome().toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + id + ".txt";
                    cabecalho(f, b, loc, txt(b, loc, "rel.prontuario.titulo", a.getNome().toUpperCase(loc)), s);
                    int[] idade = Datas.idade(a.getDataNascimento(), LocalDate.now());
                    f.format("%s%n", txt(b, loc, "rel.prontuario.especie", a.getEspecie(), nulo(a.getRaca()),
                                         String.format(loc, "%.2f", a.getPeso())));
                    String idadeTexto = idade == null ? "-" : txt(b, loc, "rel.prontuario.idade", idade[0], idade[1]);
                    f.format("%s%n", txt(b, loc, "rel.prontuario.nascimento",
                                         a.getDataNascimento() == null ? "-" : Datas.dataPorExtenso(a.getDataNascimento(), loc),
                                         idadeTexto));
                    f.format("%s%n%n", txt(b, loc, "rel.prontuario.tutor", a.getTutorNome(), nulo(a.getTutorTelefone())));
                    f.format("%s%n%s%n", txt(b, loc, "rel.prontuario.historico"), TRACO);
                    for (Consulta c : d.consultas().listar(null, null, null, 0, id, null, true, true))
                    {   f.format("%s  [%s]  %s (%s)%n", Datas.porExtenso(c.getDataHora(), loc),
                                 txt(b, loc, "rel.status." + c.getStatus()).toUpperCase(loc),
                                 c.getVetNome(), c.getVetCrmv());
                        if (c.getDiagnostico() != null)
                            f.format("  %s%n", txt(b, loc, "rel.prontuario.diagnostico", c.getDiagnostico()));
                        if (c.getObservacoes() != null)
                            f.format("  %s%n", txt(b, loc, "rel.prontuario.observacoes", c.getObservacoes()));
                        for (Prescricao p : c.getPrescricoes())
                            f.format("  %s%n", txt(b, loc, "rel.prontuario.rx", p.getMedicamento(), nulo(p.getPosologia()), p.getDuracaoDias()));
                        f.format("%n");
                    }
                    break;
                }
                case "receita":
                {   int id = Despachante.inteiro(r, "id");
                    Consulta c = d.consultas().buscarPorId(id);
                    if (c == null)
                        throw new ErroNegocio("erro.naoEncontrado");
                    nome = "receita-" + id + ".txt";
                    cabecalho(f, b, loc, txt(b, loc, "rel.receita.titulo"), s);
                    f.format("%s%n%s%n%s%n%n",
                             txt(b, loc, "rel.receita.paciente", c.getAnimalNome(), c.getAnimalEspecie()),
                             txt(b, loc, "rel.receita.tutor", c.getTutorNome()),
                             txt(b, loc, "rel.receita.data", Datas.porExtenso(c.getDataHora(), loc)));
                    int n = 1;
                    for (Prescricao p : c.getPrescricoes())
                        f.format("%d. %s%n   %s%n%n", n++, p.getMedicamento(),
                                 txt(b, loc, "rel.receita.item", nulo(p.getPosologia()), p.getDuracaoDias()));
                    f.format("%n%n            ______________________________%n            %s - %s%n", c.getVetNome(), c.getVetCrmv());
                    break;
                }
                default:
                    throw new ErroNegocio("erro.parametro");
            }
        }
        ArrayList<Object> linhas = new ArrayList<>(List.of(sb.toString().split("\\R", -1)));
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("nomeArquivo", nome);
        m.put("linhas", linhas);
        return m;
    }

    private static void cabecalho(Formatter f, ResourceBundle b, Locale loc, String titulo, Sessao s)
    {   f.format("%s%n  %s%n  %s%n%s%n", LINHA, txt(b, loc, "rel.cabecalho"), titulo, LINHA);
        f.format("%s%n%n", txt(b, loc, "rel.emitido", Datas.formatarComDateFormat(LocalDateTime.now(), loc),
                               s.getUsuario().getNome()));
    }

    private static String corta(String s, int n)
    {   if (s == null)
            return "-";
        return s.length() <= n ? s : s.substring(0, n - 1) + ".";
    }

    private static String nulo(String s)
    {   return s == null || s.isEmpty() ? "-" : s;
    }
}

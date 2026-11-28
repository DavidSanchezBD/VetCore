package com.vetcore.servidor.servico;

import com.vetcore.comum.Mensagem;
import com.vetcore.servidor.modelo.Animal;
import com.vetcore.servidor.modelo.Consulta;
import com.vetcore.servidor.modelo.Prescricao;
import com.vetcore.servidor.modelo.Tutor;
import com.vetcore.servidor.rede.Sessao;
import com.vetcore.servidor.util.Datas;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Relatorios em TEXTO PURO montados com java.util.Formatter (o mesmo da aula 16,
 * so que escrevendo num StringBuilder). O cliente recebe o texto e grava o
 * arquivo .txt na maquina do usuario.
 */
final class Relatorios
{   private static final String LINHA = "=".repeat(72);
    private static final String TRACO = "-".repeat(72);

    private Relatorios() { }

    static Object gerar(String tipo, Mensagem r, Sessao s, Despachante d) throws SQLException
    {   StringBuilder sb = new StringBuilder();
        String nome;
        try (Formatter f = new Formatter(sb))
        {   switch (tipo)
            {   case "agenda":
                {   LocalDate dia = r.param("data").isEmpty() ? LocalDate.now() : Datas.data(r.param("data"));
                    nome = "agenda-" + dia + ".txt";
                    cabecalho(f, "AGENDA DO DIA " + dia.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")), s);
                    List<Consulta> lista = d.consultas().listar(dia, dia, null, 0, 0, null, false, false);
                    f.format("%-6s %-12s %-18s %-22s %-10s%n", "HORA", "PACIENTE", "TUTOR", "VETERINARIO", "STATUS");
                    f.format("%s%n", TRACO);
                    for (Consulta c : lista)
                        f.format("%-6s %-12s %-18s %-22s %-10s%n", c.getDataHora().toLocalTime(), corta(c.getAnimalNome(), 12),
                                 corta(c.getTutorNome(), 18), corta(c.getVetNome(), 22), c.getStatus());
                    f.format("%s%nTotal: %d consulta(s)%n", TRACO, lista.size());
                    break;
                }
                case "tutores":
                {   nome = "tutores-" + LocalDate.now() + ".txt";
                    cabecalho(f, "CADASTRO DE TUTORES", s);
                    List<Tutor> lista = d.tutores().listar("");
                    f.format("%-28s %-15s %-16s %-7s %s%n", "NOME", "CPF", "TELEFONE", "ANIMAIS", "E-MAIL");
                    f.format("%s%n", TRACO);
                    for (Tutor t : lista)
                        f.format("%-28s %-15s %-16s %-7d %s%n", corta(t.getNome(), 28), t.getCpf(), nulo(t.getTelefone()),
                                 t.getQtdAnimais(), nulo(t.getEmail()));
                    f.format("%s%nTotal: %d tutor(es)%n", TRACO, lista.size());
                    break;
                }
                case "prontuario":
                {   int id = Despachante.inteiro(r, "id");
                    Animal a = d.animais().buscarPorId(id);
                    if (a == null)
                        throw new ErroNegocio("erro.naoEncontrado");
                    nome = "prontuario-" + a.getNome().toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + id + ".txt";
                    cabecalho(f, "PRONTUARIO - " + a.getNome().toUpperCase(), s);
                    int[] idade = Datas.idade(a.getDataNascimento(), LocalDate.now());
                    f.format("Especie: %s   Raca: %s   Peso: %.2f kg%n", a.getEspecie(), nulo(a.getRaca()), a.getPeso());
                    f.format("Nascimento: %s   Idade: %s%n", a.getDataNascimento() == null ? "-" : a.getDataNascimento(),
                             idade == null ? "-" : idade[0] + " ano(s) e " + idade[1] + " mes(es)");
                    f.format("Tutor: %s   Telefone: %s%n%n", a.getTutorNome(), nulo(a.getTutorTelefone()));
                    f.format("HISTORICO DE CONSULTAS%n%s%n", TRACO);
                    for (Consulta c : d.consultas().listar(null, null, null, 0, id, null, true, true))
                    {   f.format("%s  [%s]  %s (%s)%n", c.getDataHora().format(Datas.BR_DATA_HORA), c.getStatus().toUpperCase(),
                                 c.getVetNome(), c.getVetCrmv());
                        if (c.getDiagnostico() != null)
                            f.format("  Diagnostico: %s%n", c.getDiagnostico());
                        if (c.getObservacoes() != null)
                            f.format("  Observacoes: %s%n", c.getObservacoes());
                        for (Prescricao p : c.getPrescricoes())
                            f.format("  Rx: %s - %s - %d dia(s)%n", p.getMedicamento(), nulo(p.getPosologia()), p.getDuracaoDias());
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
                    cabecalho(f, "RECEITUARIO VETERINARIO", s);
                    f.format("Paciente: %s (%s)%nTutor: %s%nData: %s%n%n", c.getAnimalNome(), c.getAnimalEspecie(),
                             c.getTutorNome(), c.getDataHora().format(Datas.BR_DATA_HORA));
                    int n = 1;
                    for (Prescricao p : c.getPrescricoes())
                        f.format("%d. %s%n   %s, por %d dia(s)%n%n", n++, p.getMedicamento(), nulo(p.getPosologia()), p.getDuracaoDias());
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

    private static void cabecalho(Formatter f, String titulo, Sessao s)
    {   f.format("%s%n  VetCore - Gestao de Clinica Veterinaria%n  %s%n%s%n", LINHA, titulo, LINHA);
        f.format("Emitido em %s por %s%n%n", LocalDateTime.now().format(Datas.BR_DATA_HORA), s.getUsuario().getNome());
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

package com.vetcore.servidor.log;

import com.vetcore.servidor.util.Datas;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Registro de auditoria do servidor em ARQUIVO TEXTO (aula 16).
 *
 * Cada dia tem seu arquivo logs/auditoria-AAAA-MM-DD.txt, com uma linha por evento:
 *   2026-11-24 14:30:12;127.0.0.1:53122;admin;SEGURANCA;LOGIN;Login aceito
 * Gravacao com Formatter (em modo "acrescentar") e leitura com Scanner, como na aula.
 *
 * Varias threads (uma por cliente) registram ao mesmo tempo, por isso os metodos
 * que mexem no arquivo sao synchronized.
 */
public final class Auditoria
{   public enum Tipo { INFO, DADOS, SEGURANCA, ERRO }

    /** Uma linha do log. */
    public static class Registro
    {   public final LocalDateTime quando;
        public final String origem, usuario, acao, detalhe;
        public final Tipo tipo;

        Registro(LocalDateTime quando, String origem, String usuario, Tipo tipo, String acao, String detalhe)
        {   this.quando = quando;
            this.origem = origem;
            this.usuario = usuario;
            this.tipo = tipo;
            this.acao = acao;
            this.detalhe = detalhe;
        }
    }

    private static final int MAX_MEMORIA = 2000;
    private static File pasta = new File("logs");
    private static final List<Registro> recentes = new ArrayList<>();
    private static final List<Consumer<Registro>> ouvintes = new CopyOnWriteArrayList<>();

    private Auditoria() { }

    public static void setPasta(File p)
    {   pasta = p;
    }

    public static File getPasta()                       { return pasta; }
    public static void aoRegistrar(Consumer<Registro> c) { ouvintes.add(c); }

    public static void info(String acao, String detalhe)
    {   registrar("servidor", "-", Tipo.INFO, acao, detalhe);
    }

    public static synchronized void registrar(String origem, String usuario, Tipo tipo, String acao, String detalhe)
    {   Registro r = new Registro(LocalDateTime.now().withNano(0), limpa(origem), limpa(usuario), tipo, limpa(acao), limpa(detalhe));
        recentes.add(r);
        if (recentes.size() > MAX_MEMORIA)
            recentes.remove(0);
        grava(r);
        for (Consumer<Registro> c : ouvintes)
            c.accept(r);
        System.out.printf("[%s] %-9s %-22s %-12s %s %s%n", r.quando.format(Datas.LOG), r.tipo, r.origem, r.usuario, r.acao, r.detalhe);
    }

    public static synchronized List<Registro> recentes()
    {   return new ArrayList<>(recentes);
    }

    private static File arquivoDo(LocalDate dia)
    {   return new File(pasta, "auditoria-" + dia + ".txt");
    }

    private static void grava(Registro r)
    {   pasta.mkdirs();
        try (Formatter output = new Formatter(new FileOutputStream(arquivoDo(r.quando.toLocalDate()), true),
                                              StandardCharsets.UTF_8.name()))
        {   output.format("%s;%s;%s;%s;%s;%s%n", r.quando.format(Datas.LOG), r.origem, r.usuario, r.tipo, r.acao, r.detalhe);
        }
        catch (FileNotFoundException | java.io.UnsupportedEncodingException e)
        {   System.err.println("Nao foi possivel gravar o log: " + e.getMessage());
        }
    }

    /** Le o arquivo de hoje (Scanner) para mostrar o historico quando o painel abre. */
    public static synchronized void carregarHoje()
    {   File f = arquivoDo(LocalDate.now());
        if (!f.exists())
            return;
        try (Scanner input = new Scanner(f, StandardCharsets.UTF_8))
        {   while (input.hasNextLine())
            {   String[] c = input.nextLine().split(";", 6);
                if (c.length < 6)
                    continue;           // linha mal formatada
                try
                {   recentes.add(new Registro(LocalDateTime.parse(c[0], Datas.LOG), c[1], c[2], Tipo.valueOf(c[3]), c[4], c[5]));
                }
                catch (RuntimeException e)
                {   // ignora linha invalida
                }
            }
            while (recentes.size() > MAX_MEMORIA)
                recentes.remove(0);
        }
        catch (IOException e)
        {   System.err.println("Nao foi possivel ler o log: " + e.getMessage());
        }
    }

    /** Campos nao podem ter ';' nem quebra de linha (estragariam o formato do arquivo). */
    private static String limpa(String s)
    {   return s == null ? "" : s.replace(';', ',').replace('\n', ' ').replace('\r', ' ');
    }
}

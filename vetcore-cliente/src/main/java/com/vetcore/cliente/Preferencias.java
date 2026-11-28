package com.vetcore.cliente;

import com.vetcore.comum.Protocolo;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Formatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * Preferencias do cliente num ARQUIVO TEXTO (aula 16) em ~/.vetcore/cliente.txt:
 * ultimo servidor usado, porta, idioma e tema. Leitura com Scanner, gravacao com Formatter.
 */
public class Preferencias
{   private final File arquivo;
    private final Map<String, String> valores = new LinkedHashMap<>();

    public Preferencias()
    {   this(new File(new File(System.getProperty("user.home"), ".vetcore"), "cliente.txt"));
    }

    public Preferencias(File arquivo)
    {   this.arquivo = arquivo;
        valores.put("servidor.host", "localhost");
        valores.put("servidor.porta", String.valueOf(Protocolo.PORTA_PADRAO));
        valores.put("idioma", "pt_BR");
        valores.put("tema", "escuro");
        carregar();
    }

    private void carregar()
    {   if (!arquivo.exists())
            return;
        try (Scanner in = new Scanner(arquivo, StandardCharsets.UTF_8))
        {   while (in.hasNextLine())
            {   String l = in.nextLine().trim();
                int i = l.indexOf('=');
                if (!l.startsWith("#") && i > 0)
                    valores.put(l.substring(0, i).trim(), l.substring(i + 1).trim());
            }
        }
        catch (IOException e)
        {   System.err.println("Preferencias ignoradas: " + e.getMessage());
        }
    }

    public synchronized void salvar()
    {   arquivo.getParentFile().mkdirs();
        try (Formatter out = new Formatter(arquivo, StandardCharsets.UTF_8.name()))
        {   out.format("# VetCore Cliente - preferencias%n");
            for (Map.Entry<String, String> e : valores.entrySet())
                out.format("%s=%s%n", e.getKey(), e.getValue());
        }
        catch (IOException e)
        {   System.err.println("Nao foi possivel salvar as preferencias: " + e.getMessage());
        }
    }

    public String get(String chave)                     { return valores.getOrDefault(chave, ""); }

    public synchronized void set(String chave, String valor)
    {   valores.put(chave, valor == null ? "" : valor.replace('\n', ' ').trim());
        salvar();
    }

    public int getPorta()
    {   try
        {   return Integer.parseInt(get("servidor.porta"));
        }
        catch (NumberFormatException e)
        {   return Protocolo.PORTA_PADRAO;
        }
    }
}

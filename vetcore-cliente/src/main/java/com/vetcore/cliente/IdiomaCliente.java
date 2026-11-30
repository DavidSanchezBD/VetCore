package com.vetcore.cliente;

import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.TreeMap;
import java.util.Map;

/**
 * Internacionalizacao do cliente Swing (aula 15) com Locale + ResourceBundle.
 * Suporta 5 idiomas (pt_BR, en_US, es_ES, fr_FR, it_IT) com troca ao vivo
 * por meio de ouvintes registrados pelas telas abertas.
 */
public final class IdiomaCliente
{   private static final String BUNDLE = "i18n.cliente";

    public static final Locale[] SUPORTADOS =
    {   new Locale("pt", "BR"), new Locale("en", "US"), new Locale("es", "ES"),
        new Locale("fr", "FR"), new Locale("it", "IT")
    };

    private static Locale atual = SUPORTADOS[0];
    private static ResourceBundle bn = carrega(atual);
    private static final List<Runnable> ouvintes = new ArrayList<>();

    private IdiomaCliente() { }

    private static ResourceBundle carrega(Locale l)
    {   return ResourceBundle.getBundle(BUNDLE, l,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }

    /** "pt_BR" -> Locale suportado (ou portugues se nao reconhecer). */
    public static Locale paraLocale(String codigo)
    {   if (codigo != null)
            for (Locale l : SUPORTADOS)
                if (l.toString().equalsIgnoreCase(codigo) || l.toLanguageTag().equalsIgnoreCase(codigo))
                    return l;
        return SUPORTADOS[0];
    }

    public static synchronized void setIdioma(Locale l)
    {   if (l == null)
            return;
        atual = l;
        bn = carrega(l);
        for (Runnable r : new ArrayList<>(ouvintes))
            r.run();
    }

    public static synchronized void aoMudar(Runnable r)
    {   if (r != null && !ouvintes.contains(r))
            ouvintes.add(r);
    }

    public static synchronized void removerOuvinte(Runnable r)
    {   ouvintes.remove(r);
    }

    public static Locale getIdioma()        { return atual; }

    public static String get(String chave)
    {   if (chave == null)
            return "";
        try
        {   return bn.getString(chave);
        }
        catch (MissingResourceException e)
        {   return chave;
        }
    }

    public static String get(String chave, Object... args)
    {   return new MessageFormat(get(chave).replace("'", "''"), atual).format(args);
    }

    /** Traduz uma chave de erro vinda do servidor (aceita "erro.x" ou "erro.x|detalhe"). */
    public static String erro(String codigo)
    {   if (codigo == null || codigo.isBlank())
            return get("erro.interno");
        int sep = codigo.indexOf('|');
        if (sep > 0)
            return get(codigo.substring(0, sep)) + ": " + codigo.substring(sep + 1);
        return get(codigo);
    }

    /** Formata data ISO (yyyy-MM-dd) no idioma atual. */
    public static String data(String iso)
    {   if (iso == null || iso.isBlank())
            return "-";
        try
        {   LocalDate d = LocalDate.parse(iso.substring(0, Math.min(10, iso.length())));
            return d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(atual));
        }
        catch (DateTimeParseException e)
        {   return iso;
        }
    }

    /** Formata data/hora ISO (yyyy-MM-ddTHH:mm) no idioma atual. */
    public static String dataHora(String iso)
    {   if (iso == null || iso.isBlank())
            return "-";
        try
        {   String s = iso.length() > 16 ? iso.substring(0, 16) : iso;
            LocalDateTime d = LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
            return d.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(atual));
        }
        catch (DateTimeParseException e)
        {   return iso;
        }
    }

    /** Todas as chaves e textos de um idioma (usado pelos testes de paridade). */
    public static Map<String, Object> tudo(Locale l)
    {   ResourceBundle b = carrega(l);
        TreeMap<String, Object> m = new TreeMap<>();
        for (String k : b.keySet())
            m.put(k, b.getString(k));
        return m;
    }

    public static String nomeNativo(Locale l)
    {   String n = l.getDisplayLanguage(l);
        return Character.toUpperCase(n.charAt(0)) + n.substring(1) + " (" + l.getCountry() + ")";
    }
}

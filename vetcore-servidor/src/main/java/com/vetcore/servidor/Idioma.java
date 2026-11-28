package com.vetcore.servidor;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internacionalizacao do painel do servidor (aula 15): Locale + ResourceBundle.
 * Arquivos: i18n/servidor_pt_BR.properties, _en_US, _es_ES, _fr_FR e _it_IT.
 *
 * Igual a classe Idioma da aula, guarda o idioma atual e o Bundle carregado para
 * que todas as telas usem a mesma traducao. A novidade e a lista de "ouvintes":
 * quando o idioma muda, as telas abertas se redesenham na hora.
 */
public final class Idioma
{   private static final String BUNDLE = "i18n.servidor";

    public static final Locale[] SUPORTADOS =
    {   new Locale("pt", "BR"), new Locale("en", "US"), new Locale("es", "ES"),
        new Locale("fr", "FR"), new Locale("it", "IT")
    };

    private static Locale atual = SUPORTADOS[0];
    private static ResourceBundle bn = carrega(atual);
    private static final List<Runnable> ouvintes = new ArrayList<>();

    private Idioma() { }

    private static ResourceBundle carrega(Locale l)
    {   return ResourceBundle.getBundle(BUNDLE, l, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }

    public static void setIdioma(Locale idioma)
    {   atual = idioma;
        bn = carrega(idioma);
        for (Runnable r : new ArrayList<>(ouvintes))
            r.run();
    }

    /** Aceita "pt_BR", "en_US"... (formato do arquivo de configuracao). */
    public static void setIdioma(String codigo)
    {   for (Locale l : SUPORTADOS)
            if (l.toString().equalsIgnoreCase(codigo))
            {   setIdioma(l);
                return;
            }
    }

    public static Locale getIdioma()                { return atual; }
    public static void aoMudar(Runnable r)          { ouvintes.add(r); }

    public static String get(String chave)
    {   try
        {   return bn.getString(chave);
        }
        catch (MissingResourceException e)
        {   return chave;
        }
    }

    /** Texto com parametros: get("x", 3) troca {0} por 3. */
    public static String get(String chave, Object... args)
    {   return new MessageFormat(get(chave), atual).format(args);
    }

    /** Nome do idioma escrito nele mesmo (Portugues, English, Espanol...). */
    public static String nomeNativo(Locale l)
    {   String n = l.getDisplayLanguage(l);
        return Character.toUpperCase(n.charAt(0)) + n.substring(1) + " (" + l.getCountry() + ")";
    }
}

package com.vetcore.cliente;

import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.TreeMap;

/**
 * Internacionalizacao do cliente (aula 15) com Locale + ResourceBundle.
 * Os arquivos i18n/web_xx_YY.properties servem para DUAS coisas:
 *  - os textos da janela Swing do cliente;
 *  - os textos da interface web: a ponte converte o ResourceBundle inteiro em JSON
 *    e o navegador usa essas traducoes. Ou seja, quem traduz a tela e o Java.
 */
public final class IdiomaCliente
{   private static final String BUNDLE = "i18n.web";

    public static final Locale[] SUPORTADOS =
    {   new Locale("pt", "BR"), new Locale("en", "US"), new Locale("es", "ES"),
        new Locale("fr", "FR"), new Locale("it", "IT")
    };

    private static Locale atual = SUPORTADOS[0];
    private static ResourceBundle bn = carrega(atual);

    private IdiomaCliente() { }

    private static ResourceBundle carrega(Locale l)
    {   return ResourceBundle.getBundle(BUNDLE, l, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }

    /** "pt_BR" -> Locale suportado (ou portugues se nao reconhecer). */
    public static Locale paraLocale(String codigo)
    {   for (Locale l : SUPORTADOS)
            if (l.toString().equalsIgnoreCase(codigo) || l.toLanguageTag().equalsIgnoreCase(codigo))
                return l;
        return SUPORTADOS[0];
    }

    public static synchronized void setIdioma(Locale l)
    {   atual = l;
        bn = carrega(l);
    }

    public static Locale getIdioma()        { return atual; }

    public static String get(String chave)
    {   try
        {   return bn.getString(chave);
        }
        catch (MissingResourceException e)
        {   return chave;
        }
    }

    public static String get(String chave, Object... args)
    {   return new MessageFormat(get(chave).replace("'", "''"), atual).format(args);
    }

    /** Todas as chaves e textos de um idioma (vira JSON para o navegador). */
    public static Map<String, Object> tudo(Locale l)
    {   ResourceBundle b = carrega(l);
        TreeMap<String, Object> m = new TreeMap<>();
        for (String k : b.keySet())
            m.put(k, b.getString(k));
        return m;
    }

    /** Lista de idiomas para o seletor: codigo + nome no proprio idioma. */
    public static java.util.List<Object> lista()
    {   java.util.ArrayList<Object> l = new java.util.ArrayList<>();
        for (Locale x : SUPORTADOS)
        {   Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigo", x.toString());
            m.put("tag", x.toLanguageTag());
            m.put("nome", nomeNativo(x));
            l.add(m);
        }
        return l;
    }

    public static String nomeNativo(Locale l)
    {   String n = l.getDisplayLanguage(l);
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }
}

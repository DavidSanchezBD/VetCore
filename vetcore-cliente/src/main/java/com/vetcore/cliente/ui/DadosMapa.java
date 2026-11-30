package com.vetcore.cliente.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Utilitarios seguros para ler mapas e listas devolvidos pelo servidor
 * atraves de {@link com.vetcore.comum.Mensagem#getDados()}.
 */
public final class DadosMapa
{   private DadosMapa() { }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> mapa(Object o)
    {   return o instanceof Map ? (Map<String, Object>) o : Map.of();
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> listaMapas(Object o)
    {   List<Map<String, Object>> out = new ArrayList<>();
        if (o instanceof List)
            for (Object item : (List<?>) o)
                if (item instanceof Map)
                    out.add((Map<String, Object>) item);
        return out;
    }

    public static List<String> listaStrings(Object o)
    {   List<String> out = new ArrayList<>();
        if (o instanceof List)
            for (Object item : (List<?>) o)
                if (item != null)
                    out.add(String.valueOf(item));
        return out;
    }

    public static String str(Map<?, ?> m, String chave)
    {   if (m == null)
            return "";
        Object v = m.get(chave);
        return v == null ? "" : String.valueOf(v);
    }

    public static int inteiro(Map<?, ?> m, String chave)
    {   if (m == null)
            return 0;
        Object v = m.get(chave);
        if (v instanceof Number)
            return ((Number) v).intValue();
        try
        {   return v == null ? 0 : Integer.parseInt(String.valueOf(v));
        }
        catch (NumberFormatException e)
        {   return 0;
        }
    }

    public static double real(Map<?, ?> m, String chave)
    {   if (m == null)
            return 0;
        Object v = m.get(chave);
        if (v instanceof Number)
            return ((Number) v).doubleValue();
        try
        {   return v == null ? 0 : Double.parseDouble(String.valueOf(v));
        }
        catch (NumberFormatException e)
        {   return 0;
        }
    }

    public static boolean bool(Map<?, ?> m, String chave)
    {   if (m == null)
            return false;
        Object v = m.get(chave);
        if (v instanceof Boolean)
            return (Boolean) v;
        return "true".equalsIgnoreCase(String.valueOf(v));
    }

    /** Cria um mapa de parametros String -> String a partir de pares chave/valor. */
    public static Map<String, String> params(Object... pares)
    {   Map<String, String> m = new HashMap<>();
        for (int i = 0; i + 1 < pares.length; i += 2)
        {   String k = String.valueOf(pares[i]);
            Object v = pares[i + 1];
            m.put(k, v == null ? "" : String.valueOf(v));
        }
        return m;
    }
}

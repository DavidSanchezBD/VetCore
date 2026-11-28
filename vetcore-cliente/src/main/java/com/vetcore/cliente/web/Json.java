package com.vetcore.cliente.web;

import java.util.Collection;
import java.util.Map;

/**
 * Conversor minimo de objetos Java para texto JSON (o formato que o navegador entende).
 * Aceita Map, Collection, String, Number, Boolean e null - exatamente o que vem
 * dentro das Mensagens do servidor.
 */
public final class Json
{   private Json() { }

    public static String de(Object o)
    {   StringBuilder sb = new StringBuilder();
        escreve(sb, o);
        return sb.toString();
    }

    private static void escreve(StringBuilder sb, Object o)
    {   if (o == null)
            sb.append("null");
        else if (o instanceof String)
            texto(sb, (String) o);
        else if (o instanceof Number || o instanceof Boolean)
        {   String s = o.toString();
            sb.append(s.equals("NaN") || s.contains("Infinity") ? "null" : s);
        }
        else if (o instanceof Map)
        {   sb.append('{');
            boolean primeiro = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet())
            {   if (!primeiro)
                    sb.append(',');
                primeiro = false;
                texto(sb, String.valueOf(e.getKey()));
                sb.append(':');
                escreve(sb, e.getValue());
            }
            sb.append('}');
        }
        else if (o instanceof Collection)
        {   sb.append('[');
            boolean primeiro = true;
            for (Object item : (Collection<?>) o)
            {   if (!primeiro)
                    sb.append(',');
                primeiro = false;
                escreve(sb, item);
            }
            sb.append(']');
        }
        else
            texto(sb, o.toString());
    }

    private static void texto(StringBuilder sb, String s)
    {   sb.append('"');
        for (int i = 0; i < s.length(); i++)
        {   char c = s.charAt(i);
            switch (c)
            {   case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '<':  sb.append("\\u003c"); break;      // evita fechar <script> por acidente
                default:
                    if (c < 0x20 || c == 0x2028 || c == 0x2029)
                        sb.append(String.format("\\u%04x", (int) c));
                    else
                        sb.append(c);
            }
        }
        sb.append('"');
    }
}

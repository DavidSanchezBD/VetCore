package com.vetcore.servidor.util;

import java.util.regex.Pattern;

/** Validacoes de dados de cadastro (CPF, e-mail, telefone). */
public final class Validadores
{   private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Validadores() { }

    public static String soDigitos(String s)
    {   return s == null ? "" : s.replaceAll("\\D", "");
    }

    /** CPF valido pelos dois digitos verificadores (modulo 11). */
    public static boolean cpfValido(String cpf)
    {   String d = soDigitos(cpf);
        if (d.length() != 11 || d.chars().distinct().count() == 1)
            return false;
        return d.equals(cpfComDigitos(d.substring(0, 9)));
    }

    /** Recebe os 9 primeiros digitos e devolve o CPF completo com os verificadores. */
    public static String cpfComDigitos(String base9)
    {   StringBuilder cpf = new StringBuilder(base9);
        for (int etapa = 0; etapa < 2; etapa++)
        {   int soma = 0, peso = cpf.length() + 1;
            for (int i = 0; i < cpf.length(); i++)
                soma += (cpf.charAt(i) - '0') * peso--;
            int resto = soma % 11;
            cpf.append(resto < 2 ? 0 : 11 - resto);
        }
        return cpf.toString();
    }

    /** 12345678909 -> 123.456.789-09 */
    public static String formataCpf(String cpf)
    {   String d = soDigitos(cpf);
        if (d.length() != 11)
            return cpf;
        return d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
    }

    public static boolean emailValido(String email)
    {   return email == null || email.isBlank() || EMAIL.matcher(email.trim()).matches();
    }

    public static boolean telefoneValido(String tel)
    {   if (tel == null || tel.isBlank())
            return true;
        int n = soDigitos(tel).length();
        return n == 10 || n == 11;
    }

    /** 11987654321 -> (11) 98765-4321 */
    public static String formataTelefone(String tel)
    {   String d = soDigitos(tel);
        if (d.length() == 11)
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 7) + "-" + d.substring(7);
        if (d.length() == 10)
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 6) + "-" + d.substring(6);
        return tel == null ? "" : tel.trim();
    }
}

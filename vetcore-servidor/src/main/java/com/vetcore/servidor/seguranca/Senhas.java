package com.vetcore.servidor.seguranca;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Manipulacao de senhas (aula 14).
 *
 * Na aula a senha vinha de um JPasswordField e era comparada direto com a tabela
 * login_senha. Aqui a ideia e a mesma, mas o banco nunca guarda a senha:
 *  - cada usuario recebe um SAL aleatorio de 16 bytes (SecureRandom);
 *  - guardamos PBKDF2-HMAC-SHA256(senha, sal, 120.000 iteracoes);
 *  - no login recalculamos e comparamos em tempo constante (MessageDigest.isEqual).
 * Se o banco vazar, quem pegar o hash nao descobre a senha facilmente.
 *
 * Tambem ficam aqui as regras de senha forte e o gerador de senha temporaria.
 */
public final class Senhas
{   private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACOES = 120_000;
    private static final int TAM_HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final int TAMANHO_MINIMO = 8;
    public static final int MAX_TENTATIVAS = 5;
    public static final int MINUTOS_BLOQUEIO = 5;

    private Senhas() { }

    /** Gera o texto que vai para a coluna senha_hash. */
    public static String gerarHash(char[] senha)
    {   byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        byte[] hash = pbkdf2(senha, sal, ITERACOES);
        return "pbkdf2$" + ITERACOES + "$" + Base64.getEncoder().encodeToString(sal)
             + "$" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean confere(char[] senha, String armazenado)
    {   if (senha == null || armazenado == null)
            return false;
        String[] partes = armazenado.split("\\$");
        if (partes.length != 4 || !partes[0].equals("pbkdf2"))
            return false;
        try
        {   int iteracoes = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            return MessageDigest.isEqual(esperado, pbkdf2(senha, sal, iteracoes));
        }
        catch (IllegalArgumentException e)
        {   return false;
        }
    }

    private static byte[] pbkdf2(char[] senha, byte[] sal, int iteracoes)
    {   PBEKeySpec spec = new PBEKeySpec(senha, sal, iteracoes, TAM_HASH_BITS);
        try
        {   return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        }
        catch (GeneralSecurityException e)
        {   throw new IllegalStateException("PBKDF2 indisponivel nesta JVM", e);
        }
        finally
        {   spec.clearPassword();
        }
    }

    /**
     * Verifica as regras de senha forte. Devolve null se a senha e valida,
     * ou a chave de traducao do problema encontrado.
     */
    public static String problemaNaSenha(String senha, String login)
    {   if (senha == null || senha.length() < TAMANHO_MINIMO)
            return "erro.senha.curta";
        boolean maiuscula = false, minuscula = false, digito = false, simbolo = false;
        for (char c : senha.toCharArray())
        {   if (Character.isUpperCase(c))       maiuscula = true;
            else if (Character.isLowerCase(c))  minuscula = true;
            else if (Character.isDigit(c))      digito = true;
            else if (!Character.isWhitespace(c)) simbolo = true;
        }
        if (!maiuscula || !minuscula)
            return "erro.senha.letras";
        if (!digito)
            return "erro.senha.digito";
        if (!simbolo)
            return "erro.senha.simbolo";
        if (login != null && !login.isEmpty() && senha.toLowerCase().contains(login.toLowerCase()))
            return "erro.senha.contemLogin";
        return null;
    }

    /** Pontuacao de 0 a 4 usada pelo medidor de forca. */
    public static int forca(String senha)
    {   if (senha == null || senha.isEmpty())
            return 0;
        int pontos = 0;
        if (senha.length() >= TAMANHO_MINIMO) pontos++;
        if (senha.length() >= 12) pontos++;
        if (senha.chars().anyMatch(Character::isUpperCase) && senha.chars().anyMatch(Character::isLowerCase)) pontos++;
        if (senha.chars().anyMatch(Character::isDigit) && senha.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) pontos++;
        return pontos;
    }

    /** Senha temporaria aleatoria que ja cumpre todas as regras (ex.: Kp7#mT2x!q). */
    public static String gerarTemporaria()
    {   String mai = "ABCDEFGHJKLMNPQRSTUVWXYZ", min = "abcdefghijkmnpqrstuvwxyz",
               dig = "23456789", sim = "!@#$%&*?";
        String todos = mai + min + dig + sim;
        StringBuilder sb = new StringBuilder();
        sb.append(mai.charAt(RANDOM.nextInt(mai.length())));
        sb.append(min.charAt(RANDOM.nextInt(min.length())));
        sb.append(dig.charAt(RANDOM.nextInt(dig.length())));
        sb.append(sim.charAt(RANDOM.nextInt(sim.length())));
        while (sb.length() < 10)
            sb.append(todos.charAt(RANDOM.nextInt(todos.length())));
        // embaralha (Fisher-Yates) para a ordem nao ser previsivel
        for (int i = sb.length() - 1; i > 0; i--)
        {   int j = RANDOM.nextInt(i + 1);
            char t = sb.charAt(i);
            sb.setCharAt(i, sb.charAt(j));
            sb.setCharAt(j, t);
        }
        return sb.toString();
    }
}

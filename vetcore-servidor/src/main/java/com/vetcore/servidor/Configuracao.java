package com.vetcore.servidor;

import com.vetcore.comum.Protocolo;
import com.vetcore.comum.cripto.CryptoAES;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Formatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * Configuracao do servidor guardada no ARQUIVO TEXTO config/servidor.txt
 * (acesso a arquivos texto, aula 16: leitura com Scanner e gravacao com Formatter).
 *
 * Formato: uma linha "chave=valor" por configuracao; linhas com # sao comentarios.
 *
 * A senha do MySQL nao fica em texto puro: e cifrada com AES (aula 17) usando a
 * chave do arquivo config/config.aes, e gravada como "AES:<Base64>".
 */
public class Configuracao
{   private final File pasta;
    private final File arquivo;
    private final Map<String, String> valores = new LinkedHashMap<>();

    public Configuracao(File pasta)
    {   this.pasta = pasta;
        this.arquivo = new File(pasta, "servidor.txt");
        padroes();
    }

    private void padroes()
    {   valores.put("servidor.porta", String.valueOf(Protocolo.PORTA_PADRAO));
        valores.put("db.host", "localhost");
        valores.put("db.porta", "3306");
        valores.put("db.nome", "vetcore_db");
        valores.put("db.usuario", "root");
        valores.put("db.senha", "");
        valores.put("idioma", "pt_BR");
    }

    public File getPasta()      { return pasta; }
    public boolean existe()     { return arquivo.exists(); }

    // ------------------------------------------------------------ leitura
    public void carregar() throws IOException
    {   if (!arquivo.exists())
            return;
        try (Scanner input = new Scanner(arquivo, StandardCharsets.UTF_8))
        {   while (input.hasNextLine())
            {   String linha = input.nextLine().trim();
                if (linha.isEmpty() || linha.startsWith("#"))
                    continue;
                int igual = linha.indexOf('=');
                if (igual <= 0)
                    continue;               // linha mal formatada: ignora
                valores.put(linha.substring(0, igual).trim(), linha.substring(igual + 1).trim());
            }
        }
    }

    // ------------------------------------------------------------ gravacao
    public void salvar() throws IOException
    {   pasta.mkdirs();
        try (Formatter output = new Formatter(arquivo, StandardCharsets.UTF_8.name()))
        {   output.format("# VetCore - configuracao do servidor%n");
            output.format("# Gerado automaticamente. A senha do banco esta cifrada com AES.%n");
            for (Map.Entry<String, String> e : valores.entrySet())
                output.format("%s=%s%n", e.getKey(), e.getValue());
        }
        catch (FileNotFoundException e)
        {   throw new IOException("Nao foi possivel gravar " + arquivo, e);
        }
    }

    // ------------------------------------------------------------ acesso
    public String get(String chave)                 { return valores.getOrDefault(chave, ""); }
    public void set(String chave, String valor)     { valores.put(chave, valor == null ? "" : valor.trim()); }

    public int getInt(String chave, int padrao)
    {   try
        {   return Integer.parseInt(get(chave));
        }
        catch (NumberFormatException e)
        {   return padrao;
        }
    }

    /** Devolve a senha do banco ja decifrada. */
    public String getSenhaBanco()
    {   String v = get("db.senha");
        if (!v.startsWith("AES:"))
            return v;                                // senha antiga em texto puro
        try
        {   byte[] claro = chaveLocal().decifra(Base64.getDecoder().decode(v.substring(4)));
            return new String(claro, StandardCharsets.UTF_8);
        }
        catch (IOException | GeneralSecurityException | IllegalArgumentException e)
        {   return "";
        }
    }

    /** Cifra e guarda a senha do banco (precisa chamar salvar() depois). */
    public void setSenhaBanco(String senha) throws IOException
    {   if (senha == null || senha.isEmpty())
        {   set("db.senha", "");
            return;
        }
        try
        {   byte[] cifra = chaveLocal().cifra(senha.getBytes(StandardCharsets.UTF_8));
            set("db.senha", "AES:" + Base64.getEncoder().encodeToString(cifra));
        }
        catch (GeneralSecurityException e)
        {   throw new IOException("Falha ao cifrar a senha", e);
        }
    }

    private CryptoAES chaveLocal() throws IOException, GeneralSecurityException
    {   return CryptoAES.carregaOuGera(new File(pasta, "config.aes"));
    }

    public String getUrlJdbc()
    {   return "jdbc:mysql://" + get("db.host") + ":" + get("db.porta") + "/" + get("db.nome")
             + "?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=UTF-8"
             + "&allowPublicKeyRetrieval=true&connectTimeout=5000";
    }
}

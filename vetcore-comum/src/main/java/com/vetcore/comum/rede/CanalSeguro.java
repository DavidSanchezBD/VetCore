package com.vetcore.comum.rede;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.Protocolo;
import com.vetcore.comum.cripto.Checksum;
import com.vetcore.comum.cripto.CryptoAES;
import com.vetcore.comum.cripto.CryptoRSA;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.util.Arrays;
import java.util.Base64;

/**
 * Canal cifrado sobre um Socket TCP (Java Sockets, aulas 20 a 23).
 *
 * Igual ao chat da aula, cada mensagem e UMA linha de texto (PrintWriter/BufferedReader).
 * A diferenca e o que vai dentro da linha:
 *
 *   Mensagem --ObjectOutputStream--> bytes --AES (IV aleatorio)--> cifra
 *            --+ 1 byte de CRC-8--> quadro --Base64--> linha
 *
 * Aperto de mao (handshake):
 *   1. servidor envia "VETCORE/2 RSA <chave publica>";
 *   2. cliente sorteia uma chave AES de 128 bits, cifra com a chave publica e envia "AES <...>";
 *   3. servidor decifra com a chave privada: os dois lados agora tem a mesma chave AES;
 *   4. servidor manda um evento "bemvindo" ja cifrado, provando que deu certo.
 *
 * {@link #enviar} e synchronized porque varias threads escrevem no mesmo socket
 * (a thread que responde as requisicoes e as que fazem broadcast de eventos).
 */
public class CanalSeguro implements Closeable
{   private static final int MAX_LINHA = 16 * 1024 * 1024;    // 16 MB por mensagem

    /** So estas classes podem ser desserializadas (protege contra objetos maliciosos). */
    private static final ObjectInputFilter FILTRO = ObjectInputFilter.Config.createFilter(
            "maxdepth=30;maxrefs=200000;maxbytes=" + MAX_LINHA + ";"
          + "com.vetcore.comum.Mensagem;com.vetcore.comum.Mensagem$Tipo;"
          + "java.lang.Enum;java.lang.String;java.lang.Number;java.lang.Integer;java.lang.Long;"
          + "java.lang.Double;java.lang.Boolean;java.lang.Object;java.math.BigDecimal;java.math.BigInteger;"
          + "java.util.HashMap;java.util.LinkedHashMap;java.util.ArrayList;java.util.Map$Entry;!*");

    private final Socket socket;
    private final BufferedReader entrada;
    private final PrintWriter saida;
    private CryptoAES aes;
    private String impressaoDigital = "";

    private CanalSeguro(Socket socket) throws IOException
    {   this.socket = socket;
        this.entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.saida = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), false);
    }

    // =====================================================================
    //  Aperto de mao
    // =====================================================================

    /** Lado SERVIDOR: publica a chave RSA e recebe a chave AES de sessao. */
    public static CanalSeguro comoServidor(Socket socket, CryptoRSA rsa) throws IOException
    {   CanalSeguro c = new CanalSeguro(socket);
        PublicKey pub = rsa.getChavePublica();
        c.impressaoDigital = CryptoRSA.impressaoDigital(pub);
        c.saida.println(Protocolo.VERSAO + " RSA " + Base64.getEncoder().encodeToString(pub.getEncoded()));
        c.saida.flush();

        String linha = c.lerLinha();
        if (linha == null || !linha.startsWith("AES "))
            throw new IOException("Handshake invalido: cliente nao enviou a chave AES");
        try
        {   byte[] chave = rsa.decifra(Base64.getDecoder().decode(linha.substring(4).trim()));
            if (chave.length != 16 && chave.length != 24 && chave.length != 32)
                throw new IOException("Tamanho de chave AES invalido");
            c.aes = new CryptoAES(chave);
        }
        catch (GeneralSecurityException | IllegalArgumentException e)
        {   throw new IOException("Handshake invalido: " + e.getMessage(), e);
        }
        c.enviar(Mensagem.evento(Protocolo.EV_BEMVINDO, Protocolo.VERSAO));
        return c;
    }

    /** Lado CLIENTE: recebe a chave publica, gera e envia a chave AES de sessao. */
    public static CanalSeguro comoCliente(Socket socket) throws IOException
    {   CanalSeguro c = new CanalSeguro(socket);
        String linha = c.lerLinha();
        String prefixo = Protocolo.VERSAO + " RSA ";
        if (linha == null || !linha.startsWith(prefixo))
            throw new IOException("Isso nao parece um servidor VetCore (" + (linha == null ? "sem resposta" : abrevia(linha)) + ")");
        try
        {   PublicKey pub = CryptoRSA.publicaDeBytes(Base64.getDecoder().decode(linha.substring(prefixo.length()).trim()));
            c.impressaoDigital = CryptoRSA.impressaoDigital(pub);
            c.aes = CryptoAES.novaChave();
            byte[] chaveCifrada = CryptoRSA.cifra(c.aes.getChaveBruta(), pub);
            c.saida.println("AES " + Base64.getEncoder().encodeToString(chaveCifrada));
            c.saida.flush();
        }
        catch (GeneralSecurityException | IllegalArgumentException e)
        {   throw new IOException("Handshake invalido: " + e.getMessage(), e);
        }
        Mensagem ola = c.receber();
        if (ola == null || !Protocolo.EV_BEMVINDO.equals(ola.getComando()))
            throw new IOException("O servidor nao confirmou a chave de sessao");
        return c;
    }

    // =====================================================================
    //  Envio e recebimento
    // =====================================================================

    public synchronized void enviar(Mensagem m) throws IOException
    {   try
        {   ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream oos = new ObjectOutputStream(bytes))
            {   oos.writeObject(m);
            }
            byte[] quadro = Checksum.anexaCrc8(aes.cifra(bytes.toByteArray()));
            saida.println(Base64.getEncoder().encodeToString(quadro));
            saida.flush();
            if (saida.checkError())
                throw new IOException("Conexao perdida ao enviar");
        }
        catch (GeneralSecurityException e)
        {   throw new IOException("Falha ao cifrar: " + e.getMessage(), e);
        }
    }

    /** Bloqueia ate chegar uma mensagem. Devolve null se o outro lado fechou a conexao. */
    public Mensagem receber() throws IOException
    {   String linha = lerLinha();
        if (linha == null)
            return null;
        byte[] quadro;
        try
        {   quadro = Base64.getDecoder().decode(linha.trim());
        }
        catch (IllegalArgumentException e)
        {   throw new IOException("Quadro nao esta em Base64");
        }
        if (!Checksum.verificaCrc8(quadro))
            throw new IOException("CRC-8 nao confere: quadro corrompido");
        try
        {   byte[] cifra = Arrays.copyOf(quadro, quadro.length - 1);
            byte[] claro = aes.decifra(cifra);
            try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(claro)))
            {   ois.setObjectInputFilter(FILTRO);
                Object o = ois.readObject();
                if (!(o instanceof Mensagem))
                    throw new IOException("Objeto inesperado no canal");
                return (Mensagem) o;
            }
        }
        catch (GeneralSecurityException e)
        {   throw new IOException("Falha ao decifrar (chave errada?)", e);
        }
        catch (InvalidClassException | ClassNotFoundException e)
        {   throw new IOException("Classe recusada pelo filtro: " + e.getMessage(), e);
        }
    }

    /** readLine com limite de tamanho (um cliente mal-intencionado nao estoura a memoria). */
    private String lerLinha() throws IOException
    {   StringBuilder sb = new StringBuilder();
        int c;
        while ((c = entrada.read()) != -1)
        {   if (c == '\n')
                break;
            if (c != '\r')
                sb.append((char) c);
            if (sb.length() > MAX_LINHA)
                throw new IOException("Linha grande demais");
        }
        if (c == -1 && sb.length() == 0)
            return null;
        return sb.toString();
    }

    private static String abrevia(String s)
    {   return s.length() > 40 ? s.substring(0, 40) + "..." : s;
    }

    public String getImpressaoDigital()   { return impressaoDigital; }
    public Socket getSocket()             { return socket; }
    public String getEnderecoRemoto()
    {   return socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
    }

    @Override
    public void close()
    {   try
        {   socket.close();
        }
        catch (IOException e)
        {   // ja estava fechado
        }
    }
}

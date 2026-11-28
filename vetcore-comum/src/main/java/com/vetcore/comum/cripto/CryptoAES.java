package com.vetcore.comum.cripto;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Criptografia SIMETRICA AES (base: CryptoAES da aula 17 do Prof. Calvetti).
 * A mesma chave cifra e decifra.
 *
 * Diferenca importante em relacao a aula: a aula usava IV zerado. Aqui cada mensagem
 * recebe um IV aleatorio de 16 bytes, que vai grudado na frente do texto cifrado.
 * Com IV fixo, duas mensagens iguais gerariam cifras iguais (vazaria informacao).
 *
 * Usada em dois lugares:
 *  - chave de SESSAO de cada conexao cliente/servidor (gerada pelo cliente, 128 bits);
 *  - chave do arquivo de configuracao do servidor (cifra a senha do MySQL no disco).
 */
public class CryptoAES
{   private static final String ALGORITMO = "AES/CBC/PKCS5Padding";
    private static final int TAM_IV = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKey chave;

    public CryptoAES(SecretKey chave)
    {   this.chave = chave;
    }

    public CryptoAES(byte[] chaveBruta)
    {   this(new SecretKeySpec(chaveBruta, "AES"));
    }

    public static CryptoAES novaChave() throws GeneralSecurityException
    {   KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(128);
        return new CryptoAES(kg.generateKey());
    }

    /** Le a chave do arquivo (serializada, como na aula) ou cria uma nova e grava. */
    public static CryptoAES carregaOuGera(File arquivo) throws IOException, GeneralSecurityException
    {   if (arquivo.exists())
        {   try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(arquivo)))
            {   return new CryptoAES((SecretKey) ois.readObject());
            }
            catch (ClassNotFoundException | ClassCastException e)
            {   throw new IOException("Arquivo de chave AES invalido: " + arquivo, e);
            }
        }
        CryptoAES nova = novaChave();
        if (arquivo.getParentFile() != null)
            arquivo.getParentFile().mkdirs();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(arquivo)))
        {   oos.writeObject(nova.chave);
        }
        return nova;
    }

    public byte[] getChaveBruta()
    {   return chave.getEncoded();
    }

    /** Devolve IV (16 bytes) + texto cifrado. */
    public byte[] cifra(byte[] texto) throws GeneralSecurityException
    {   byte[] iv = new byte[TAM_IV];
        RANDOM.nextBytes(iv);
        Cipher aescf = Cipher.getInstance(ALGORITMO);
        aescf.init(Cipher.ENCRYPT_MODE, chave, new IvParameterSpec(iv));
        byte[] cifrado = aescf.doFinal(texto);

        byte[] saida = new byte[TAM_IV + cifrado.length];
        System.arraycopy(iv, 0, saida, 0, TAM_IV);
        System.arraycopy(cifrado, 0, saida, TAM_IV, cifrado.length);
        return saida;
    }

    /** Recebe IV + texto cifrado (o formato gerado por {@link #cifra}). */
    public byte[] decifra(byte[] ivMaisCifra) throws GeneralSecurityException
    {   if (ivMaisCifra == null || ivMaisCifra.length <= TAM_IV)
            throw new GeneralSecurityException("Mensagem cifrada curta demais");
        byte[] iv = Arrays.copyOfRange(ivMaisCifra, 0, TAM_IV);
        Cipher aescf = Cipher.getInstance(ALGORITMO);
        aescf.init(Cipher.DECRYPT_MODE, chave, new IvParameterSpec(iv));
        return aescf.doFinal(ivMaisCifra, TAM_IV, ivMaisCifra.length - TAM_IV);
    }
}

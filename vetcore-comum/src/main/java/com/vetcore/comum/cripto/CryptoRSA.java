package com.vetcore.comum.cripto;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.RSAKeyGenParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import javax.crypto.Cipher;

/**
 * Criptografia ASSIMETRICA RSA (base: CryptoRSA da aula 17 do Prof. Calvetti).
 *
 * No VetCore o RSA so e usado no aperto de mao: o servidor publica a chave publica,
 * o cliente cifra com ela a chave AES de sessao e so o servidor (dono da privada)
 * consegue abrir. Depois disso a conversa segue em AES, que e muito mais rapido.
 *
 * Ajustes em relacao a classe da aula:
 *  - o par de chaves pode ficar em memoria ou ser gravado/lido de arquivo
 *    (ObjectOutputStream, igual a aula) para o servidor manter a mesma identidade;
 *  - OAEP no lugar de PKCS#1 v1.5 (padding recomendado hoje para cifrar chaves).
 */
public class CryptoRSA
{   public static final int RSAKEYSIZE = 2048;
    private static final String ALGORITMO = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";

    private KeyPair par;

    public void geraParDeChaves() throws GeneralSecurityException
    {   KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(new RSAKeyGenParameterSpec(RSAKEYSIZE, RSAKeyGenParameterSpec.F4));
        par = kpg.generateKeyPair();
    }

    /** Le o par de chaves dos arquivos; se nao existirem, gera um novo e grava. */
    public void carregaOuGera(File fPub, File fPrv) throws IOException, GeneralSecurityException
    {   if (fPub.exists() && fPrv.exists())
        {   try
            {   par = new KeyPair((PublicKey) leObjeto(fPub), (PrivateKey) leObjeto(fPrv));
                return;
            }
            catch (ClassNotFoundException | ClassCastException e)
            {   // arquivo corrompido: gera de novo
            }
        }
        geraParDeChaves();
        if (fPub.getParentFile() != null)
            fPub.getParentFile().mkdirs();
        gravaObjeto(fPub, par.getPublic());
        gravaObjeto(fPrv, par.getPrivate());
    }

    public KeyPair getPar()                { return par; }
    public PublicKey getChavePublica()     { return par.getPublic(); }

    public static byte[] cifra(byte[] texto, PublicKey pub) throws GeneralSecurityException
    {   Cipher rsacf = Cipher.getInstance(ALGORITMO);
        rsacf.init(Cipher.ENCRYPT_MODE, pub);
        return rsacf.doFinal(texto);
    }

    public byte[] decifra(byte[] cifrado) throws GeneralSecurityException
    {   Cipher rsacf = Cipher.getInstance(ALGORITMO);
        rsacf.init(Cipher.DECRYPT_MODE, par.getPrivate());
        return rsacf.doFinal(cifrado);
    }

    /** Reconstroi a chave publica recebida pela rede (formato X.509). */
    public static PublicKey publicaDeBytes(byte[] x509) throws GeneralSecurityException
    {   return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(x509));
    }

    /**
     * "Impressao digital" da chave publica: SHA-256 em hexadecimal, em grupos de 4.
     * O cliente mostra esse valor na tela; se mudar, alguem trocou o servidor.
     */
    public static String impressaoDigital(PublicKey pub)
    {   try
        {   byte[] h = MessageDigest.getInstance("SHA-256").digest(pub.getEncoded());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++)       // 16 primeiros bytes ja bastam para conferir
            {   if (i > 0 && i % 2 == 0)
                    sb.append(':');
                sb.append(String.format("%02X", h[i]));
            }
            return sb.toString();
        }
        catch (GeneralSecurityException e)
        {   return "?";
        }
    }

    // ---------------- auxiliares (iguais a aula) ----------------
    private static void gravaObjeto(File f, Object o) throws IOException
    {   try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(f)))
        {   oos.writeObject(o);
        }
    }

    private static Object leObjeto(File f) throws IOException, ClassNotFoundException
    {   try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f)))
        {   return ois.readObject();
        }
    }
}

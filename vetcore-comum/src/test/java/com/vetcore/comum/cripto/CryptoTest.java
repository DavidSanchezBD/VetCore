package com.vetcore.comum.cripto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Testes da criptografia AES e RSA (aula 17). */
class CryptoTest
{
    @TempDir
    File pasta;

    @Test
    void aesCifraEDecifraDeVolta() throws Exception
    {   CryptoAES aes = CryptoAES.novaChave();
        byte[] texto = "Rex tomou a vacina V10".getBytes(StandardCharsets.UTF_8);
        byte[] cifra = aes.cifra(texto);
        assertNotEquals(new String(texto, StandardCharsets.UTF_8), new String(cifra, StandardCharsets.UTF_8));
        assertArrayEquals(texto, aes.decifra(cifra));
    }

    @Test
    void aesComIvAleatorioGeraCifrasDiferentesParaOMesmoTexto() throws Exception
    {   CryptoAES aes = CryptoAES.novaChave();
        byte[] texto = "mesmo texto".getBytes(StandardCharsets.UTF_8);
        assertFalse(java.util.Arrays.equals(aes.cifra(texto), aes.cifra(texto)));
    }

    @Test
    void aesComChaveErradaFalha() throws Exception
    {   byte[] cifra = CryptoAES.novaChave().cifra("segredo".getBytes(StandardCharsets.UTF_8));
        CryptoAES outra = CryptoAES.novaChave();
        assertThrows(GeneralSecurityException.class, () -> outra.decifra(cifra));
    }

    @Test
    void aesGravaELeAChaveDoArquivo() throws Exception
    {   File f = new File(pasta, "chave.aes");
        CryptoAES a = CryptoAES.carregaOuGera(f);
        CryptoAES b = CryptoAES.carregaOuGera(f);
        assertArrayEquals(a.getChaveBruta(), b.getChaveBruta());
    }

    @Test
    void rsaCifraComPublicaEDecifraComPrivada() throws Exception
    {   CryptoRSA rsa = new CryptoRSA();
        rsa.geraParDeChaves();
        byte[] chaveAes = CryptoAES.novaChave().getChaveBruta();
        byte[] cifrada = CryptoRSA.cifra(chaveAes, rsa.getChavePublica());
        assertArrayEquals(chaveAes, rsa.decifra(cifrada));
    }

    @Test
    void rsaMantemAMesmaIdentidadeEntreExecucoes() throws Exception
    {   File pub = new File(pasta, "pub.key");
        File prv = new File(pasta, "prv.key");
        CryptoRSA a = new CryptoRSA();
        a.carregaOuGera(pub, prv);
        CryptoRSA b = new CryptoRSA();
        b.carregaOuGera(pub, prv);
        assertEquals(CryptoRSA.impressaoDigital(a.getChavePublica()),
                     CryptoRSA.impressaoDigital(b.getChavePublica()));
    }
}

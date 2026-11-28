package com.vetcore.comum.cripto;

/**
 * Codigos de verificacao de integridade vistos na aula 18:
 *  - Checksum por Soma e Complemento de 2 (1 byte);
 *  - CRC-8 com polinomio 0x07 (x^8 + x^2 + x + 1).
 *
 * No VetCore cada quadro que passa pelo socket leva 1 byte de CRC-8 no final.
 * Quem recebe calcula o CRC do quadro inteiro (dados + CRC): se der 0, chegou intacto.
 * Isso detecta corrupcao acidental; quem garante o sigilo e a criptografia AES.
 */
public final class Checksum
{   private static final int POLINOMIO_CRC8 = 0x07;

    private Checksum() { }

    // ---------- Checksum (Soma e Complemento de 2) ----------

    public static int soma(byte[] dados)
    {   if (dados == null)
            throw new IllegalArgumentException("Os dados nao podem ser nulos.");
        int soma = 0;
        for (byte b : dados)
            soma += b & 0xFF;          // & 0xFF evita byte negativo
        soma &= 0xFF;                  // descarta o excedente
        return (~soma + 1) & 0xFF;     // complemento de 2
    }

    /** Integro se a soma de dados + checksum terminar em 0x00. */
    public static boolean verificaSoma(byte[] dadosComChecksum)
    {   if (dadosComChecksum == null || dadosComChecksum.length == 0)
            return false;
        int soma = 0;
        for (byte b : dadosComChecksum)
            soma += b & 0xFF;
        return (soma & 0xFF) == 0;
    }

    // ---------- CRC-8 ----------

    /** Resto da divisao polinomial modulo 2 (XOR) dos dados pelo polinomio. */
    public static int crc8(byte[] dados, int inicio, int tamanho)
    {   int crc = 0x00;
        for (int i = inicio; i < inicio + tamanho; i++)
        {   crc ^= dados[i] & 0xFF;
            for (int bit = 0; bit < 8; bit++)
            {   if ((crc & 0x80) != 0)
                    crc = (crc << 1) ^ POLINOMIO_CRC8;
                else
                    crc <<= 1;
                crc &= 0xFF;
            }
        }
        return crc;
    }

    public static int crc8(byte[] dados)
    {   if (dados == null)
            throw new IllegalArgumentException("Os dados nao podem ser nulos.");
        return crc8(dados, 0, dados.length);
    }

    /** Copia os dados e acrescenta 1 byte de CRC-8 no final. */
    public static byte[] anexaCrc8(byte[] dados)
    {   byte[] saida = new byte[dados.length + 1];
        System.arraycopy(dados, 0, saida, 0, dados.length);
        saida[dados.length] = (byte) crc8(dados);
        return saida;
    }

    /** Integro se o CRC de (dados + CRC) for 0. */
    public static boolean verificaCrc8(byte[] dadosComCrc)
    {   if (dadosComCrc == null || dadosComCrc.length == 0)
            return false;
        return crc8(dadosComCrc) == 0;
    }
}

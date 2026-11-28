package com.vetcore.comum.cripto;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Testes (TDD, aula 19) dos codigos de verificacao da aula 18. */
class ChecksumTest
{
    @Test
    void somaEComplementoDe2DoExemploDoSlide()
    {   // "Casa1": 0x43+0x61+0x73+0x61+0x31 = 0x1A9 -> 0xA9 -> complemento de 2 = 0x57 ('W')
        assertEquals(0x57, Checksum.soma("Casa1".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void somaVerificaQuandoOChecksumVaiJunto()
    {   assertTrue(Checksum.verificaSoma("Casa1W".getBytes(StandardCharsets.US_ASCII)));
        assertFalse(Checksum.verificaSoma("Casa2W".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void crc8ValorDeConferenciaPadrao()
    {   // valor de "check" do CRC-8 (poly 0x07) para "123456789"
        assertEquals(0xF4, Checksum.crc8("123456789".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void crc8DetectaUmBitTrocado()
    {   byte[] quadro = Checksum.anexaCrc8("VetCore".getBytes(StandardCharsets.UTF_8));
        assertTrue(Checksum.verificaCrc8(quadro));
        quadro[2] ^= 0x01;
        assertFalse(Checksum.verificaCrc8(quadro));
    }

    @Test
    void dadosNulosSaoRecusados()
    {   assertThrows(IllegalArgumentException.class, () -> Checksum.soma(null));
        assertThrows(IllegalArgumentException.class, () -> Checksum.crc8(null));
        assertFalse(Checksum.verificaCrc8(new byte[0]));
    }
}

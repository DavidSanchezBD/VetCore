package com.vetcore.servidor;

import static org.junit.jupiter.api.Assertions.*;

import com.vetcore.servidor.seguranca.Senhas;
import com.vetcore.servidor.util.Datas;
import com.vetcore.servidor.util.Validadores;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Testes (TDD, aula 19) das regras de senha, agenda, datas, validacao e configuracao. */
class RegrasTest
{
    // ------------------------------------------------------------ senhas
    @Test
    void hashDaSenhaConfereSoComASenhaCerta()
    {   String hash = Senhas.gerarHash("Vet@2026".toCharArray());
        assertTrue(hash.startsWith("pbkdf2$"));
        assertFalse(hash.contains("Vet@2026"));
        assertTrue(Senhas.confere("Vet@2026".toCharArray(), hash));
        assertFalse(Senhas.confere("vet@2026".toCharArray(), hash));
    }

    @Test
    void mesmaSenhaGeraHashesDiferentesPorCausaDoSal()
    {   assertNotEquals(Senhas.gerarHash("Igual#123".toCharArray()), Senhas.gerarHash("Igual#123".toCharArray()));
    }

    @Test
    void regrasDeSenhaForte()
    {   assertEquals("erro.senha.curta", Senhas.problemaNaSenha("Ab1!", "x"));
        assertEquals("erro.senha.letras", Senhas.problemaNaSenha("abcdefg1!", "x"));
        assertEquals("erro.senha.digito", Senhas.problemaNaSenha("Abcdefgh!", "x"));
        assertEquals("erro.senha.simbolo", Senhas.problemaNaSenha("Abcdefgh1", "x"));
        assertEquals("erro.senha.contemLogin", Senhas.problemaNaSenha("Marina@2026", "marina"));
        assertNull(Senhas.problemaNaSenha("Vet@2026", "ana"));
    }

    @Test
    void senhaTemporariaJaCumpreAsRegras()
    {   for (int i = 0; i < 50; i++)
            assertNull(Senhas.problemaNaSenha(Senhas.gerarTemporaria(), "usuario"));
    }

    // ------------------------------------------------------------ datas e agenda
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 24, 10, 0);   // terca-feira

    @Test
    void horarioValidoNaAgenda()
    {   assertNull(Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 24, 14, 30), AGORA));
        assertNull(Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 28, 11, 30), AGORA));   // sabado ate 12h
    }

    @Test
    void horariosRecusados()
    {   assertEquals("erro.agenda.passado", Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 24, 9, 0), AGORA));
        assertEquals("erro.agenda.domingo", Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 29, 10, 0), AGORA));
        assertEquals("erro.agenda.intervalo", Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 25, 10, 15), AGORA));
        assertEquals("erro.agenda.foraExpediente", Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 25, 7, 30), AGORA));
        assertEquals("erro.agenda.foraExpediente", Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 25, 17, 45).withMinute(30).plusMinutes(30), AGORA));
        assertEquals("erro.agenda.foraExpediente", Datas.problemaNoHorario(LocalDateTime.of(2026, 11, 28, 12, 0), AGORA));
    }

    @Test
    void horariosDoDiaRespeitamOExpediente()
    {   assertEquals(20, Datas.horariosDoDia(LocalDate.of(2026, 11, 24)).size());   // 08:00..17:30
        assertEquals(8, Datas.horariosDoDia(LocalDate.of(2026, 11, 28)).size());    // sabado 08:00..11:30
        assertEquals(0, Datas.horariosDoDia(LocalDate.of(2026, 11, 29)).size());    // domingo
    }

    @Test
    void idadeEAniversario()
    {   LocalDate hoje = LocalDate.of(2026, 11, 24);
        assertArrayEquals(new int[] { 4, 2 }, Datas.idade(LocalDate.of(2022, 9, 10), hoje));
        assertEquals(0, Datas.diasAteAniversario(LocalDate.of(2020, 11, 24), hoje));
        assertEquals(1, Datas.diasAteAniversario(LocalDate.of(2020, 11, 25), hoje));
        assertEquals(364, Datas.diasAteAniversario(LocalDate.of(2020, 11, 23), hoje));
    }

    @Test
    void conversaoIso()
    {   assertEquals(LocalDateTime.of(2026, 12, 1, 7, 40), Datas.dataHora("2026-12-01T07:40"));
        assertEquals(LocalDateTime.of(2026, 12, 1, 7, 40), Datas.dataHora("2026-12-01T07:40:59"));
        assertThrows(IllegalArgumentException.class, () -> Datas.dataHora("01/12/2026"));
    }

    // ------------------------------------------------------------ validadores
    @Test
    void cpf()
    {   assertTrue(Validadores.cpfValido("529.982.247-25"));
        assertTrue(Validadores.cpfValido("52998224725"));
        assertFalse(Validadores.cpfValido("529.982.247-24"));
        assertFalse(Validadores.cpfValido("111.111.111-11"));
        assertEquals("52998224725", Validadores.cpfComDigitos("529982247"));
        assertEquals("529.982.247-25", Validadores.formataCpf("52998224725"));
    }

    @Test
    void emailETelefone()
    {   assertTrue(Validadores.emailValido("ana@vetcore.com.br"));
        assertTrue(Validadores.emailValido(""));
        assertFalse(Validadores.emailValido("ana@"));
        assertTrue(Validadores.telefoneValido("(11) 98765-4321"));
        assertFalse(Validadores.telefoneValido("1234"));
        assertEquals("(11) 98765-4321", Validadores.formataTelefone("11987654321"));
    }

    // ------------------------------------------------------------ arquivo texto + AES
    @TempDir
    File pasta;

    @Test
    void configuracaoGravaELeArquivoTextoComSenhaCifrada() throws Exception
    {   Configuracao c = new Configuracao(pasta);
        c.set("db.host", "10.0.0.5");
        c.setSenhaBanco("SenhaDoBanco!");
        c.salvar();

        String texto = java.nio.file.Files.readString(new File(pasta, "servidor.txt").toPath());
        assertTrue(texto.contains("db.host=10.0.0.5"));
        assertFalse(texto.contains("SenhaDoBanco!"));          // senha nao aparece em claro
        assertTrue(texto.contains("db.senha=AES:"));

        Configuracao lida = new Configuracao(pasta);
        lida.carregar();
        assertEquals("10.0.0.5", lida.get("db.host"));
        assertEquals("SenhaDoBanco!", lida.getSenhaBanco());
    }

    @Test
    void cincoIdiomasTemTodasAsChaves()
    {   for (String bundle : new String[] { "i18n.servidor", "i18n.relatorios" })
        {   java.util.ResourceBundle base = java.util.ResourceBundle.getBundle(bundle, Idioma.SUPORTADOS[0]);
            for (java.util.Locale l : Idioma.SUPORTADOS)
            {   java.util.ResourceBundle b = java.util.ResourceBundle.getBundle(bundle, l,
                        java.util.ResourceBundle.Control.getNoFallbackControl(java.util.ResourceBundle.Control.FORMAT_DEFAULT));
                for (String k : base.keySet())
                    assertTrue(b.containsKey(k), bundle + " (" + l + ") sem a chave " + k);
            }
        }
        assertEquals(5, Idioma.SUPORTADOS.length);
    }

    @Test
    void formatacaoDeDatasPorLocale()
    {   LocalDateTime dt = LocalDateTime.of(2026, 12, 1, 7, 40);
        for (java.util.Locale l : Idioma.SUPORTADOS)
        {   assertFalse(Datas.porExtenso(dt, l).isBlank());
            assertFalse(Datas.dataPorExtenso(dt.toLocalDate(), l).isBlank());
            assertFalse(Datas.formatarComDateFormat(dt, l).isBlank());
        }
    }
}

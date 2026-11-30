package com.vetcore.cliente;

import static org.junit.jupiter.api.Assertions.*;

import com.vetcore.cliente.ui.DadosMapa;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Testes do cliente Swing: traducoes nos 5 idiomas, datas localizadas, DadosMapa e preferencias. */
class ClienteTest
{
    @Test
    void cincoIdiomasComAsMesmasChaves()
    {   Set<String> base = new TreeSet<>(IdiomaCliente.tudo(IdiomaCliente.SUPORTADOS[0]).keySet());
        assertTrue(base.size() > 300, "pt_BR deveria ter todas as chaves");
        for (Locale l : IdiomaCliente.SUPORTADOS)
        {   Set<String> outro = new TreeSet<>(IdiomaCliente.tudo(l).keySet());
            Set<String> faltando = new TreeSet<>(base);
            faltando.removeAll(outro);
            Set<String> sobrando = new TreeSet<>(outro);
            sobrando.removeAll(base);
            assertTrue(faltando.isEmpty(), l + " sem as chaves " + faltando);
            assertTrue(sobrando.isEmpty(), l + " com chaves a mais " + sobrando);
        }
        assertEquals(5, IdiomaCliente.SUPORTADOS.length);
    }

    @Test
    void traducaoComParametroDatasEListener()
    {   int[] chamadas = { 0 };
        Runnable listener = () -> chamadas[0]++;
        IdiomaCliente.aoMudar(listener);
        try
        {   IdiomaCliente.setIdioma(new Locale("en", "US"));
            assertEquals("Connected to 10.0.0.5:5050", IdiomaCliente.get("launcher.status.conectado", "10.0.0.5:5050"));
            assertFalse(IdiomaCliente.dataHora("2026-12-01T07:40").isBlank());

            IdiomaCliente.setIdioma(new Locale("fr", "FR"));
            assertTrue(IdiomaCliente.get("launcher.sobre").contains("Java Swing"));

            IdiomaCliente.setIdioma(new Locale("pt", "BR"));
            assertEquals("Desconectado", IdiomaCliente.get("launcher.status.desconectado"));
            assertEquals(3, chamadas[0]);
        }
        finally
        {   IdiomaCliente.removerOuvinte(listener);
        }
    }

    @Test
    void dadosMapaLeCamposComSeguranca()
    {   Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", "Thor");
        m.put("id", 42);
        m.put("peso", 32.5);
        m.put("ativo", true);
        assertEquals("Thor", DadosMapa.str(m, "nome"));
        assertEquals("", DadosMapa.str(m, "inexistente"));
        assertEquals(42, DadosMapa.inteiro(m, "id"));
        assertEquals(32.5, DadosMapa.real(m, "peso"), 0.001);
        assertTrue(DadosMapa.bool(m, "ativo"));
        assertEquals(1, DadosMapa.listaMapas(List.of(m)).size());
    }

    @TempDir
    File pasta;

    @Test
    void preferenciasGravamELeemArquivoTexto()
    {   File f = new File(pasta, "cliente.txt");
        Preferencias p = new Preferencias(f);
        p.set("servidor.host", "192.168.0.10");
        p.set("servidor.porta", "6000");
        p.set("tema", "claro");
        Preferencias lida = new Preferencias(f);
        assertEquals("192.168.0.10", lida.get("servidor.host"));
        assertEquals(6000, lida.getPorta());
        assertEquals("pt_BR", lida.get("idioma"));
        assertEquals("claro", lida.get("tema"));
    }
}

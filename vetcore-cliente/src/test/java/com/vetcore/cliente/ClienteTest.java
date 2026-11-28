package com.vetcore.cliente;

import static org.junit.jupiter.api.Assertions.*;

import com.vetcore.cliente.web.Json;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Testes do cliente: traducoes, JSON e preferencias em arquivo texto. */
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
    void traducaoComParametroEApostrofo()
    {   IdiomaCliente.setIdioma(new Locale("en", "US"));
        assertEquals("Connected to 10.0.0.5:5050", IdiomaCliente.get("launcher.status.conectado", "10.0.0.5:5050"));
        IdiomaCliente.setIdioma(new Locale("fr", "FR"));
        assertTrue(IdiomaCliente.get("launcher.confirmaSair").contains("L'interface"));
        IdiomaCliente.setIdioma(new Locale("pt", "BR"));
        assertEquals("Desconectado", IdiomaCliente.get("launcher.status.desconectado"));
    }

    @Test
    void jsonEscapaTextoEConverteEstruturas()
    {   Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", "Thor \"o grande\"\n<b>");
        m.put("idade", 4);
        m.put("peso", 32.5);
        m.put("ativo", true);
        m.put("nada", null);
        List<Object> l = new ArrayList<>();
        l.add(1);
        l.add("dois");
        m.put("lista", l);
        assertEquals("{\"nome\":\"Thor \\\"o grande\\\"\\n\\u003cb>\",\"idade\":4,\"peso\":32.5,\"ativo\":true,\"nada\":null,\"lista\":[1,\"dois\"]}",
                     Json.de(m));
    }

    @TempDir
    File pasta;

    @Test
    void preferenciasGravamELeemArquivoTexto()
    {   File f = new File(pasta, "cliente.txt");
        Preferencias p = new Preferencias(f);
        p.set("servidor.host", "192.168.0.10");
        p.set("servidor.porta", "6000");
        Preferencias lida = new Preferencias(f);
        assertEquals("192.168.0.10", lida.get("servidor.host"));
        assertEquals(6000, lida.getPorta());
        assertEquals("pt_BR", lida.get("idioma"));
    }
}

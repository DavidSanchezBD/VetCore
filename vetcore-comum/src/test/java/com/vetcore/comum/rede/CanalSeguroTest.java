package com.vetcore.comum.rede;

import static org.junit.jupiter.api.Assertions.*;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.cripto.CryptoRSA;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Teste de ponta a ponta do canal cifrado usando sockets de verdade (loopback). */
class CanalSeguroTest
{
    @Test
    void handshakeEEcoDeUmaRequisicao() throws Exception
    {   CryptoRSA rsa = new CryptoRSA();
        rsa.geraParDeChaves();

        try (ServerSocket ss = new ServerSocket(0))
        {   // "servidor" numa thread: responde a primeira requisicao com eco dos parametros
            CompletableFuture<String> digitalServidor = CompletableFuture.supplyAsync(() ->
            {   try (Socket s = ss.accept(); CanalSeguro c = CanalSeguro.comoServidor(s, rsa))
                {   Mensagem req = c.receber();
                    LinkedHashMap<String, Object> dados = new LinkedHashMap<>();
                    dados.put("eco", req.param("nome"));
                    dados.put("lista", new ArrayList<>(java.util.List.of(1, 2, 3)));
                    c.enviar(Mensagem.resposta(req.getId(), dados));
                    return c.getImpressaoDigital();
                }
                catch (Exception e)
                {   throw new RuntimeException(e);
                }
            });

            try (CanalSeguro cli = CanalSeguro.comoCliente(new Socket("127.0.0.1", ss.getLocalPort())))
            {   Map<String, String> p = new HashMap<>();
                p.put("nome", "Thor 🐶 ação");
                cli.enviar(Mensagem.requisicao(7, "eco", p));
                Mensagem r = cli.receber();

                assertEquals(Mensagem.Tipo.RESPOSTA, r.getTipo());
                assertEquals(7, r.getId());
                assertTrue(r.isOk());
                @SuppressWarnings("unchecked")
                Map<String, Object> d = (Map<String, Object>) r.getDados();
                assertEquals("Thor 🐶 ação", d.get("eco"));
                assertEquals(java.util.List.of(1, 2, 3), d.get("lista"));
                assertEquals(digitalServidor.get(5, TimeUnit.SECONDS), cli.getImpressaoDigital());
            }
        }
    }

    @Test
    void clienteRecusaServidorQueNaoFalaOProtocolo() throws Exception
    {   try (ServerSocket ss = new ServerSocket(0))
        {   CompletableFuture.runAsync(() ->
            {   try (Socket s = ss.accept())
                {   s.getOutputStream().write("HTTP/1.1 200 OK\r\n".getBytes());
                    s.getOutputStream().flush();
                    Thread.sleep(200);
                }
                catch (Exception e)
                {   // ignora
                }
            });
            assertThrows(java.io.IOException.class,
                () -> CanalSeguro.comoCliente(new Socket("127.0.0.1", ss.getLocalPort())));
        }
    }
}

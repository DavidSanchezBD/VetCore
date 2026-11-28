package com.vetcore.cliente.rede;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.Protocolo;
import com.vetcore.comum.rede.CanalSeguro;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Conexao do CLIENTE com o servidor VetCore (Java Sockets bidirecional + Threads).
 *
 * Como o navegador pode fazer varios pedidos ao mesmo tempo e o servidor ainda
 * empurra eventos (chat, avisos), o cliente NAO pode simplesmente "enviar e esperar
 * a proxima linha". A solucao (parecida com o cliente do chat da aula 23):
 *  - uma THREAD LEITORA fica lendo o socket o tempo todo;
 *  - cada requisicao leva um id unico; quem pediu espera num CompletableFuture
 *    guardado num ConcurrentHashMap;
 *  - quando chega uma RESPOSTA, a thread leitora completa o futuro daquele id;
 *  - quando chega um EVENTO, ela repassa para os ouvintes (a ponte web).
 */
public class ConexaoServidor
{   private static final long TIMEOUT_MS = 20_000;

    private final AtomicLong proximoId = new AtomicLong(1);
    private final Map<Long, CompletableFuture<Mensagem>> pendentes = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Consumer<Mensagem>> ouvintesEvento = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Runnable> ouvintesEstado = new CopyOnWriteArrayList<>();

    private volatile CanalSeguro canal;
    private volatile String host = "localhost";
    private volatile int porta = Protocolo.PORTA_PADRAO;
    private volatile String ultimoErro = "";
    private volatile Map<String, Object> sessao;          // resposta do login (quem esta logado)

    // ------------------------------------------------------------ conexao
    public synchronized void conectar(String host, int porta) throws IOException
    {   desconectar();
        this.host = host;
        this.porta = porta;
        Socket s = new Socket();
        try
        {   s.connect(new InetSocketAddress(host, porta), 5000);
            s.setTcpNoDelay(true);
            s.setSoTimeout(15_000);                       // limite para o handshake
            canal = CanalSeguro.comoCliente(s);
            s.setSoTimeout(0);
        }
        catch (IOException e)
        {   s.close();
            ultimoErro = e.getMessage() == null ? e.toString() : e.getMessage();
            avisaEstado();
            throw e;
        }
        ultimoErro = "";
        Thread leitora = new Thread(this::lacoDeLeitura, "vetcore-leitora");
        leitora.setDaemon(true);
        leitora.start();
        avisaEstado();
    }

    public synchronized void desconectar()
    {   CanalSeguro c = canal;
        canal = null;
        sessao = null;
        if (c != null)
            c.close();
        falhaPendentes("erro.semConexao");
    }

    /** Roda na thread leitora ate o socket fechar. */
    private void lacoDeLeitura()
    {   CanalSeguro meu = canal;
        try
        {   Mensagem m;
            while (meu != null && (m = meu.receber()) != null)
            {   if (m.getTipo() == Mensagem.Tipo.RESPOSTA)
                {   CompletableFuture<Mensagem> f = pendentes.remove(m.getId());
                    if (f != null)
                        f.complete(m);
                }
                else if (m.getTipo() == Mensagem.Tipo.EVENTO)
                {   if (Protocolo.EV_DESCONECTAR.equals(m.getComando()))
                        ultimoErro = String.valueOf(m.getDados());
                    for (Consumer<Mensagem> o : ouvintesEvento)
                        o.accept(m);
                }
            }
        }
        catch (IOException e)
        {   if (canal == meu)
                ultimoErro = e.getMessage();
        }
        if (canal == meu)                               // caiu sem ninguem pedir
        {   canal = null;
            sessao = null;
            if (ultimoErro.isEmpty())
                ultimoErro = "erro.servidorFechou";
            falhaPendentes("erro.semConexao");
            avisaEstado();
        }
    }

    private void falhaPendentes(String erro)
    {   for (Long id : pendentes.keySet())
        {   CompletableFuture<Mensagem> f = pendentes.remove(id);
            if (f != null)
                f.complete(Mensagem.erro(id, erro));
        }
    }

    // ------------------------------------------------------------ requisicoes
    /** Envia um comando e espera a resposta (chamado pelas threads do servidor HTTP). */
    public Mensagem requisitar(String comando, Map<String, String> parametros)
    {   CanalSeguro c = canal;
        if (c == null)
            return Mensagem.erro(0, "erro.semConexao");
        long id = proximoId.getAndIncrement();
        CompletableFuture<Mensagem> futuro = new CompletableFuture<>();
        pendentes.put(id, futuro);
        try
        {   c.enviar(Mensagem.requisicao(id, comando, parametros));
            Mensagem r = futuro.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
            if (r.isOk() && "sessao.login".equals(comando))
                guardaSessao(r);
            if ("sessao.logout".equals(comando))
                sessao = null;
            return r;
        }
        catch (IOException e)
        {   return Mensagem.erro(id, "erro.semConexao");
        }
        catch (TimeoutException e)
        {   return Mensagem.erro(id, "erro.tempoEsgotado");
        }
        catch (InterruptedException | ExecutionException e)
        {   return Mensagem.erro(id, "erro.interno");
        }
        finally
        {   pendentes.remove(id);
        }
    }

    @SuppressWarnings("unchecked")
    private void guardaSessao(Mensagem r)
    {   if (r.getDados() instanceof Map)
            sessao = (Map<String, Object>) r.getDados();
    }

    // ------------------------------------------------------------ estado
    public boolean estaConectado()              { return canal != null; }
    public String getHost()                     { return host; }
    public int getPorta()                       { return porta; }
    public String getUltimoErro()               { return ultimoErro; }
    public Map<String, Object> getSessao()      { return sessao; }

    public String getImpressaoDigital()
    {   CanalSeguro c = canal;
        return c == null ? "" : c.getImpressaoDigital();
    }

    public void aoReceberEvento(Consumer<Mensagem> c)   { ouvintesEvento.add(c); }
    public void aoMudarEstado(Runnable r)               { ouvintesEstado.add(r); }

    private void avisaEstado()
    {   for (Runnable r : ouvintesEstado)
            r.run();
    }
}

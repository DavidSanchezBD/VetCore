package com.vetcore.servidor.rede;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.Protocolo;
import com.vetcore.comum.cripto.CryptoRSA;
import com.vetcore.servidor.log.Auditoria;
import com.vetcore.servidor.modelo.Usuario;
import com.vetcore.servidor.servico.Despachante;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Servidor multicliente com Java Sockets e Threads (aulas 20 a 23).
 *
 * Igual ao ServidorBatepapo da aula 23: uma thread fica no accept() e, para cada
 * cliente que conecta, cria uma nova thread (AtendenteCliente) que conversa so com ele.
 *
 * A lista de clientes e uma CopyOnWriteArrayList. Na aula 23 a LinkedList comum dava
 * ConcurrentModificationException quando um cliente entrava enquanto outra thread
 * percorria a lista para repassar mensagens; esta lista resolve isso.
 */
public class ServidorVetCore implements Runnable
{   private final CryptoRSA rsa;
    private final Despachante despachante;
    private final List<AtendenteCliente> clientes = new CopyOnWriteArrayList<>();
    private final List<Runnable> ouvintes = new CopyOnWriteArrayList<>();
    private volatile ServerSocket serverSocket;
    private volatile Thread threadAceite;
    private volatile int porta;

    public ServidorVetCore(CryptoRSA rsa)
    {   this.rsa = rsa;
        this.despachante = new Despachante(this);
    }

    // ------------------------------------------------------------ ciclo de vida
    public synchronized void iniciar(int porta) throws IOException
    {   if (estaRodando())
            return;
        this.porta = porta;
        serverSocket = new ServerSocket(porta);
        threadAceite = new Thread(this, "vetcore-aceite");
        threadAceite.start();
        Auditoria.info("SERVIDOR", "Escutando na porta " + porta + " | chave RSA " + CryptoRSA.impressaoDigital(rsa.getChavePublica()));
        avisaOuvintes();
    }

    public synchronized void parar()
    {   if (!estaRodando())
            return;
        try
        {   serverSocket.close();       // faz o accept() lancar excecao e a thread terminar
        }
        catch (IOException e)
        {   // ignora
        }
        for (AtendenteCliente a : clientes)
        {   a.enviar(Mensagem.evento(Protocolo.EV_DESCONECTAR, "servidor.parado"));
            a.fechar();
        }
        clientes.clear();
        serverSocket = null;
        Auditoria.info("SERVIDOR", "Servidor parado");
        avisaOuvintes();
    }

    public boolean estaRodando()
    {   return serverSocket != null && !serverSocket.isClosed();
    }

    public int getPorta()                 { return porta; }
    public CryptoRSA getRsa()             { return rsa; }
    public Despachante getDespachante()   { return despachante; }

    /** Laco do accept(): uma thread nova para cada cliente. */
    @Override
    public void run()
    {   ServerSocket ss = serverSocket;
        while (ss != null && !ss.isClosed())
        {   try
            {   Socket s = ss.accept();
                s.setTcpNoDelay(true);
                AtendenteCliente atendente = new AtendenteCliente(s, this);
                Thread t = new Thread(atendente, "vetcore-cliente-" + s.getPort());
                t.setDaemon(true);
                t.start();
            }
            catch (SocketException e)
            {   break;                  // serverSocket fechado em parar()
            }
            catch (IOException e)
            {   Auditoria.registrar("servidor", "-", Auditoria.Tipo.ERRO, "ACEITE", e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------ clientes
    void registra(AtendenteCliente a)
    {   clientes.add(a);
        avisaOuvintes();
    }

    void remove(AtendenteCliente a)
    {   clientes.remove(a);
        avisaOuvintes();
    }

    public List<AtendenteCliente> getClientes()
    {   return new ArrayList<>(clientes);
    }

    /** Envia um evento para todos os clientes LOGADOS (exceto, opcionalmente, um). */
    public void broadcast(Mensagem evento, AtendenteCliente exceto)
    {   for (AtendenteCliente a : clientes)
            if (a != exceto && a.getSessao().logado())
                a.enviar(evento);
    }

    /** Lista de usuarios online, enviada no evento de presenca. */
    public ArrayList<Object> online()
    {   ArrayList<Object> lista = new ArrayList<>();
        List<Integer> vistos = new ArrayList<>();
        for (AtendenteCliente a : clientes)
        {   Usuario u = a.getSessao().getUsuario();
            if (u != null && !vistos.contains(u.getId()))
            {   vistos.add(u.getId());
                LinkedHashMap<String, Object> m = new LinkedHashMap<>();
                m.put("id", u.getId());
                m.put("nome", u.getNome());
                m.put("perfil", u.getPerfil().name());
                lista.add(m);
            }
        }
        return lista;
    }

    public void avisaPresenca()
    {   broadcast(Mensagem.evento(Protocolo.EV_PRESENCA, online()), null);
        avisaOuvintes();
    }

    public void aoMudar(Runnable r)       { ouvintes.add(r); }

    public void avisaOuvintes()
    {   for (Runnable r : ouvintes)
            r.run();
    }
}

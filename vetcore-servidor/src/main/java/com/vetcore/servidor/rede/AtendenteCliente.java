package com.vetcore.servidor.rede;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.rede.CanalSeguro;
import com.vetcore.servidor.log.Auditoria;
import java.io.IOException;
import java.net.Socket;

/**
 * Thread que atende UM cliente (uma instancia por conexao).
 * Faz o aperto de mao criptografado e depois fica no laco:
 *   recebe requisicao -> Despachante processa -> envia resposta.
 * Eventos de outros clientes (chat, avisos) chegam por {@link #enviar}, chamado
 * por outras threads; o CanalSeguro sincroniza a escrita no socket.
 */
public class AtendenteCliente implements Runnable
{   private final Socket socket;
    private final ServidorVetCore servidor;
    private final Sessao sessao;
    private volatile CanalSeguro canal;

    public AtendenteCliente(Socket socket, ServidorVetCore servidor)
    {   this.socket = socket;
        this.servidor = servidor;
        this.sessao = new Sessao(socket.getInetAddress().getHostAddress() + ":" + socket.getPort());
    }

    public Sessao getSessao()       { return sessao; }

    @Override
    public void run()
    {   try
        {   socket.setSoTimeout(15_000);                  // handshake tem 15 s para acontecer
            canal = CanalSeguro.comoServidor(socket, servidor.getRsa());
            socket.setSoTimeout(0);
            servidor.registra(this);
            Auditoria.registrar(sessao.getOrigem(), "-", Auditoria.Tipo.SEGURANCA, "CONEXAO",
                                "Canal seguro estabelecido (RSA-2048 + AES-128)");
            Mensagem msg;
            while ((msg = canal.receber()) != null)
            {   if (msg.getTipo() != Mensagem.Tipo.REQUISICAO)
                    continue;
                sessao.contaRequisicao();
                sessao.setUltimoComando(msg.getComando());
                Mensagem resposta = servidor.getDespachante().processar(msg, this);
                canal.enviar(resposta);
                servidor.avisaOuvintes();
            }
        }
        catch (IOException e)
        {   Auditoria.registrar(sessao.getOrigem(), sessao.nomeUsuario(), Auditoria.Tipo.ERRO, "CONEXAO", e.getMessage());
        }
        finally
        {   boolean estavaLogado = sessao.logado();
            fechar();
            servidor.remove(this);
            Auditoria.registrar(sessao.getOrigem(), sessao.nomeUsuario(), Auditoria.Tipo.INFO, "DESCONEXAO",
                                sessao.getRequisicoes() + " requisicoes atendidas");
            if (estavaLogado)
                servidor.avisaPresenca();
        }
    }

    /** Envia sem lancar excecao (usado em broadcast). Se falhar, derruba a conexao. */
    public void enviar(Mensagem m)
    {   CanalSeguro c = canal;
        if (c == null)
            return;
        try
        {   c.enviar(m);
        }
        catch (IOException e)
        {   fechar();
        }
    }

    public void fechar()
    {   try
        {   socket.close();
        }
        catch (IOException e)
        {   // ja fechado
        }
    }
}

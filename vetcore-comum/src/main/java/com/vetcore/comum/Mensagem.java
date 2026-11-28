package com.vetcore.comum;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Unidade de troca entre o cliente e o servidor pelo socket.
 *
 * Tres tipos:
 *  - REQUISICAO: o cliente pede um comando (ex.: "tutores.listar") com parametros texto;
 *  - RESPOSTA:   o servidor responde a requisicao de mesmo id (ok + dados, ou erro);
 *  - EVENTO:     o servidor avisa todos os clientes sem ninguem ter pedido
 *                (mensagem de chat, aviso do administrador, dados alterados...).
 *
 * O objeto e serializado (ObjectOutputStream), cifrado com AES e enviado como uma linha
 * de texto em Base64 pelo {@link com.vetcore.comum.rede.CanalSeguro}.
 *
 * "dados" so pode conter String, numeros, Boolean, HashMap/LinkedHashMap e ArrayList
 * (o filtro de desserializacao do CanalSeguro recusa qualquer outra classe).
 */
public class Mensagem implements Serializable
{   private static final long serialVersionUID = 2L;

    public enum Tipo { REQUISICAO, RESPOSTA, EVENTO }

    private Tipo tipo;
    private long id;
    private String comando;
    private HashMap<String, String> parametros = new HashMap<>();
    private boolean ok;
    private String erro;
    private Object dados;

    private Mensagem(Tipo tipo)
    {   this.tipo = tipo;
    }

    // ---------------- fabricas ----------------

    public static Mensagem requisicao(long id, String comando, Map<String, String> parametros)
    {   Mensagem m = new Mensagem(Tipo.REQUISICAO);
        m.id = id;
        m.comando = comando;
        if (parametros != null)
            m.parametros.putAll(parametros);
        return m;
    }

    public static Mensagem resposta(long id, Object dados)
    {   Mensagem m = new Mensagem(Tipo.RESPOSTA);
        m.id = id;
        m.ok = true;
        m.dados = dados;
        return m;
    }

    public static Mensagem erro(long id, String erro)
    {   Mensagem m = new Mensagem(Tipo.RESPOSTA);
        m.id = id;
        m.ok = false;
        m.erro = erro;
        return m;
    }

    public static Mensagem evento(String nome, Object dados)
    {   Mensagem m = new Mensagem(Tipo.EVENTO);
        m.comando = nome;
        m.ok = true;
        m.dados = dados;
        return m;
    }

    // ---------------- getters ----------------

    public Tipo getTipo()                         { return tipo; }
    public long getId()                           { return id; }
    public String getComando()                    { return comando; }
    public Map<String, String> getParametros()    { return parametros; }
    public boolean isOk()                         { return ok; }
    public String getErro()                       { return erro; }
    public Object getDados()                      { return dados; }

    /** Parametro texto (nunca null: devolve "" quando nao veio). */
    public String param(String nome)
    {   String v = parametros.get(nome);
        return v == null ? "" : v.trim();
    }

    @Override
    public String toString()
    {   return tipo + "#" + id + " " + (comando == null ? "" : comando)
             + (tipo == Tipo.RESPOSTA ? (ok ? " ok" : " erro=" + erro) : "");
    }
}

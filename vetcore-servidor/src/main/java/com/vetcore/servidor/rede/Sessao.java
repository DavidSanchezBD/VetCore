package com.vetcore.servidor.rede;

import com.vetcore.servidor.modelo.Usuario;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/** Estado de uma conexao: quem esta logado, de onde e desde quando. */
public class Sessao
{   private final String origem;
    private final LocalDateTime conectadoEm = LocalDateTime.now().withNano(0);
    private final AtomicInteger requisicoes = new AtomicInteger();
    private volatile Usuario usuario;
    private volatile String ultimoComando = "";
    private volatile int falhasSeguidas;

    public Sessao(String origem)
    {   this.origem = origem;
    }

    public String getOrigem()                   { return origem; }
    public LocalDateTime getConectadoEm()       { return conectadoEm; }
    public int getRequisicoes()                 { return requisicoes.get(); }
    public int contaRequisicao()                { return requisicoes.incrementAndGet(); }
    public Usuario getUsuario()                 { return usuario; }
    public void setUsuario(Usuario u)           { this.usuario = u; }
    public boolean logado()                     { return usuario != null; }
    public String getUltimoComando()            { return ultimoComando; }
    public void setUltimoComando(String c)      { this.ultimoComando = c; }
    public int getFalhasSeguidas()              { return falhasSeguidas; }
    public void setFalhasSeguidas(int f)        { this.falhasSeguidas = f; }

    public String nomeUsuario()
    {   Usuario u = usuario;
        return u == null ? "-" : u.getLogin();
    }
}

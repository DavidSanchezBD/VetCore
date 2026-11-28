package com.vetcore.servidor.modelo;

import com.vetcore.servidor.util.Datas;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;

/** Usuario do sistema (login). O hash da senha nunca sai do servidor. */
public class Usuario
{   public enum Perfil { ADMIN, VETERINARIO, RECEPCAO }

    private int id;
    private String nome;
    private String login;
    private String senhaHash;
    private Perfil perfil = Perfil.RECEPCAO;
    private Integer veterinarioId;
    private boolean ativo = true;
    private int tentativasFalhas;
    private LocalDateTime bloqueadoAte;
    private LocalDateTime ultimoAcesso;
    private LocalDateTime senhaAlteradaEm;
    private LocalDateTime criadoEm;

    public int getId()                                  { return id; }
    public void setId(int id)                           { this.id = id; }
    public String getNome()                             { return nome; }
    public void setNome(String nome)                    { this.nome = nome; }
    public String getLogin()                            { return login; }
    public void setLogin(String login)                  { this.login = login; }
    public String getSenhaHash()                        { return senhaHash; }
    public void setSenhaHash(String h)                  { this.senhaHash = h; }
    public Perfil getPerfil()                           { return perfil; }
    public void setPerfil(Perfil p)                     { this.perfil = p; }
    public Integer getVeterinarioId()                   { return veterinarioId; }
    public void setVeterinarioId(Integer v)             { this.veterinarioId = v; }
    public boolean isAtivo()                            { return ativo; }
    public void setAtivo(boolean a)                     { this.ativo = a; }
    public int getTentativasFalhas()                    { return tentativasFalhas; }
    public void setTentativasFalhas(int t)              { this.tentativasFalhas = t; }
    public LocalDateTime getBloqueadoAte()              { return bloqueadoAte; }
    public void setBloqueadoAte(LocalDateTime d)        { this.bloqueadoAte = d; }
    public LocalDateTime getUltimoAcesso()              { return ultimoAcesso; }
    public void setUltimoAcesso(LocalDateTime d)        { this.ultimoAcesso = d; }
    public LocalDateTime getSenhaAlteradaEm()           { return senhaAlteradaEm; }
    public void setSenhaAlteradaEm(LocalDateTime d)     { this.senhaAlteradaEm = d; }
    public LocalDateTime getCriadoEm()                  { return criadoEm; }
    public void setCriadoEm(LocalDateTime d)            { this.criadoEm = d; }

    public boolean estaBloqueado(LocalDateTime agora)
    {   return bloqueadoAte != null && bloqueadoAte.isAfter(agora);
    }

    public LinkedHashMap<String, Object> paraMapa()
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("login", login);
        m.put("perfil", perfil.name());
        m.put("veterinarioId", veterinarioId);
        m.put("ativo", ativo);
        m.put("bloqueado", estaBloqueado(LocalDateTime.now()));
        m.put("ultimoAcesso", Datas.iso(ultimoAcesso));
        m.put("senhaAlteradaEm", Datas.iso(senhaAlteradaEm));
        m.put("criadoEm", Datas.iso(criadoEm));
        return m;
    }
}

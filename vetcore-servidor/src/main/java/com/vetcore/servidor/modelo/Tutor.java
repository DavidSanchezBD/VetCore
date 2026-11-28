package com.vetcore.servidor.modelo;

import java.util.LinkedHashMap;

/** Tutor (dono do animal). */
public class Tutor
{   private int id;
    private String nome;
    private String cpf;
    private String telefone;
    private String email;
    private int qtdAnimais;          // preenchido pela consulta com COUNT

    public Tutor() { }

    public Tutor(String nome, String cpf, String telefone, String email)
    {   this.nome = nome;
        this.cpf = cpf;
        this.telefone = telefone;
        this.email = email;
    }

    public int getId()                      { return id; }
    public void setId(int id)               { this.id = id; }
    public String getNome()                 { return nome; }
    public void setNome(String nome)        { this.nome = nome; }
    public String getCpf()                  { return cpf; }
    public void setCpf(String cpf)          { this.cpf = cpf; }
    public String getTelefone()             { return telefone; }
    public void setTelefone(String t)       { this.telefone = t; }
    public String getEmail()                { return email; }
    public void setEmail(String email)      { this.email = email; }
    public int getQtdAnimais()              { return qtdAnimais; }
    public void setQtdAnimais(int q)        { this.qtdAnimais = q; }

    public LinkedHashMap<String, Object> paraMapa()
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("cpf", cpf);
        m.put("telefone", telefone);
        m.put("email", email);
        m.put("qtdAnimais", qtdAnimais);
        return m;
    }

    @Override
    public String toString()                { return nome + " (" + cpf + ")"; }
}

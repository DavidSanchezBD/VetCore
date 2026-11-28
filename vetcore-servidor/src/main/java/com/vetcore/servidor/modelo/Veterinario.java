package com.vetcore.servidor.modelo;

import java.util.LinkedHashMap;

/** Medico veterinario do corpo clinico. */
public class Veterinario
{   private int id;
    private String nome;
    private String crmv;
    private String especialidade;
    private int consultasHoje;       // preenchido pela listagem

    public Veterinario() { }

    public Veterinario(String nome, String crmv, String especialidade)
    {   this.nome = nome;
        this.crmv = crmv;
        this.especialidade = especialidade;
    }

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }
    public String getNome()                     { return nome; }
    public void setNome(String nome)            { this.nome = nome; }
    public String getCrmv()                     { return crmv; }
    public void setCrmv(String crmv)            { this.crmv = crmv; }
    public String getEspecialidade()            { return especialidade; }
    public void setEspecialidade(String e)      { this.especialidade = e; }
    public int getConsultasHoje()               { return consultasHoje; }
    public void setConsultasHoje(int n)         { this.consultasHoje = n; }

    public LinkedHashMap<String, Object> paraMapa()
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("crmv", crmv);
        m.put("especialidade", especialidade);
        m.put("consultasHoje", consultasHoje);
        return m;
    }

    @Override
    public String toString()                    { return nome + " - " + crmv; }
}

package com.vetcore.servidor.modelo;

import com.vetcore.servidor.util.Datas;
import java.time.LocalDate;
import java.util.LinkedHashMap;

/** Animal (paciente). A idade e calculada a partir da data de nascimento (Period). */
public class Animal
{   private int id;
    private String nome;
    private String especie;
    private String raca;
    private double peso;
    private LocalDate dataNascimento;
    private int tutorId;
    // dados extras vindos do JOIN com tutor
    private String tutorNome;
    private String tutorTelefone;
    private LocalDate ultimaConsulta;

    public int getId()                              { return id; }
    public void setId(int id)                       { this.id = id; }
    public String getNome()                         { return nome; }
    public void setNome(String nome)                { this.nome = nome; }
    public String getEspecie()                      { return especie; }
    public void setEspecie(String especie)          { this.especie = especie; }
    public String getRaca()                         { return raca; }
    public void setRaca(String raca)                { this.raca = raca; }
    public double getPeso()                         { return peso; }
    public void setPeso(double peso)                { this.peso = peso; }
    public LocalDate getDataNascimento()            { return dataNascimento; }
    public void setDataNascimento(LocalDate d)      { this.dataNascimento = d; }
    public int getTutorId()                         { return tutorId; }
    public void setTutorId(int tutorId)             { this.tutorId = tutorId; }
    public String getTutorNome()                    { return tutorNome; }
    public void setTutorNome(String n)              { this.tutorNome = n; }
    public String getTutorTelefone()                { return tutorTelefone; }
    public void setTutorTelefone(String t)          { this.tutorTelefone = t; }
    public LocalDate getUltimaConsulta()            { return ultimaConsulta; }
    public void setUltimaConsulta(LocalDate d)      { this.ultimaConsulta = d; }

    public LinkedHashMap<String, Object> paraMapa()
    {   LocalDate hoje = LocalDate.now();
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("especie", especie);
        m.put("raca", raca);
        m.put("peso", peso);
        m.put("dataNascimento", Datas.iso(dataNascimento));
        int[] idade = Datas.idade(dataNascimento, hoje);
        m.put("idadeAnos", idade == null ? null : idade[0]);
        m.put("idadeMeses", idade == null ? null : idade[1]);
        m.put("diasAteAniversario", dataNascimento == null ? null : Datas.diasAteAniversario(dataNascimento, hoje));
        m.put("tutorId", tutorId);
        m.put("tutorNome", tutorNome);
        m.put("tutorTelefone", tutorTelefone);
        m.put("ultimaConsulta", Datas.iso(ultimaConsulta));
        return m;
    }

    @Override
    public String toString()                        { return nome + " (" + especie + ")"; }
}

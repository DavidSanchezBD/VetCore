package com.vetcore.servidor.modelo;

import com.vetcore.servidor.util.Datas;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Consulta (agendada, realizada ou cancelada) e suas prescricoes (composicao). */
public class Consulta
{   private int id;
    private int animalId;
    private int veterinarioId;
    private LocalDateTime dataHora;
    private String diagnostico;
    private String observacoes;
    private String status = "agendada";
    // dados extras vindos do JOIN
    private String animalNome;
    private String animalEspecie;
    private String tutorNome;
    private String tutorTelefone;
    private String vetNome;
    private String vetCrmv;
    private final List<Prescricao> prescricoes = new ArrayList<>();

    public int getId()                              { return id; }
    public void setId(int id)                       { this.id = id; }
    public int getAnimalId()                        { return animalId; }
    public void setAnimalId(int a)                  { this.animalId = a; }
    public int getVeterinarioId()                   { return veterinarioId; }
    public void setVeterinarioId(int v)             { this.veterinarioId = v; }
    public LocalDateTime getDataHora()              { return dataHora; }
    public void setDataHora(LocalDateTime d)        { this.dataHora = d; }
    public String getDiagnostico()                  { return diagnostico; }
    public void setDiagnostico(String d)            { this.diagnostico = d; }
    public String getObservacoes()                  { return observacoes; }
    public void setObservacoes(String o)            { this.observacoes = o; }
    public String getStatus()                       { return status; }
    public void setStatus(String s)                 { this.status = s; }
    public String getAnimalNome()                   { return animalNome; }
    public void setAnimalNome(String n)             { this.animalNome = n; }
    public String getAnimalEspecie()                { return animalEspecie; }
    public void setAnimalEspecie(String e)          { this.animalEspecie = e; }
    public String getTutorNome()                    { return tutorNome; }
    public void setTutorNome(String n)              { this.tutorNome = n; }
    public String getTutorTelefone()                { return tutorTelefone; }
    public void setTutorTelefone(String t)          { this.tutorTelefone = t; }
    public String getVetNome()                      { return vetNome; }
    public void setVetNome(String n)                { this.vetNome = n; }
    public String getVetCrmv()                      { return vetCrmv; }
    public void setVetCrmv(String c)                { this.vetCrmv = c; }
    public List<Prescricao> getPrescricoes()        { return prescricoes; }

    public LinkedHashMap<String, Object> paraMapa()
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("animalId", animalId);
        m.put("veterinarioId", veterinarioId);
        m.put("dataHora", Datas.iso(dataHora));
        m.put("diagnostico", diagnostico);
        m.put("observacoes", observacoes);
        m.put("status", status);
        m.put("animalNome", animalNome);
        m.put("animalEspecie", animalEspecie);
        m.put("tutorNome", tutorNome);
        m.put("tutorTelefone", tutorTelefone);
        m.put("vetNome", vetNome);
        m.put("vetCrmv", vetCrmv);
        ArrayList<Object> ps = new ArrayList<>();
        for (Prescricao p : prescricoes)
            ps.add(p.paraMapa());
        m.put("prescricoes", ps);
        return m;
    }
}

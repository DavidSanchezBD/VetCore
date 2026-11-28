package com.vetcore.servidor.modelo;

import java.util.LinkedHashMap;

/** Medicamento receitado em uma consulta. */
public class Prescricao
{   private int id;
    private int consultaId;
    private String medicamento;
    private String posologia;
    private int duracaoDias;

    public Prescricao() { }

    public Prescricao(int consultaId, String medicamento, String posologia, int duracaoDias)
    {   this.consultaId = consultaId;
        this.medicamento = medicamento;
        this.posologia = posologia;
        this.duracaoDias = duracaoDias;
    }

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }
    public int getConsultaId()                  { return consultaId; }
    public void setConsultaId(int c)            { this.consultaId = c; }
    public String getMedicamento()              { return medicamento; }
    public void setMedicamento(String m)        { this.medicamento = m; }
    public String getPosologia()                { return posologia; }
    public void setPosologia(String p)          { this.posologia = p; }
    public int getDuracaoDias()                 { return duracaoDias; }
    public void setDuracaoDias(int d)           { this.duracaoDias = d; }

    public LinkedHashMap<String, Object> paraMapa()
    {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("consultaId", consultaId);
        m.put("medicamento", medicamento);
        m.put("posologia", posologia);
        m.put("duracaoDias", duracaoDias);
        return m;
    }
}

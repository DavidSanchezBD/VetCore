package com.vetcore.model;

import java.sql.Timestamp;

public class Consulta {
    private int id;
    private int animalId;
    private int veterinarioId;
    private Timestamp dataHora;
    private String diagnostico;
    private String observacoes;
    private String status;

    // Dados extras que puxaremos com JOIN na tabela de veterinários
    private String vetNome;
    private String vetCrmv;

    // --- GETTERS E SETTERS COMPLETOS ---

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAnimalId() {
        return animalId;
    }

    public void setAnimalId(int animalId) {
        this.animalId = animalId;
    }

    public int getVeterinarioId() {
        return veterinarioId;
    }

    public void setVeterinarioId(int veterinarioId) {
        this.veterinarioId = veterinarioId;
    }

    public Timestamp getDataHora() {
        return dataHora;
    }

    public void setDataHora(Timestamp dataHora) {
        this.dataHora = dataHora;
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public void setDiagnostico(String diagnostico) {
        this.diagnostico = diagnostico;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getVetNome() {
        return vetNome;
    }

    public void setVetNome(String vetNome) {
        this.vetNome = vetNome;
    }

    public String getVetCrmv() {
        return vetCrmv;
    }

    public void setVetCrmv(String vetCrmv) {
        this.vetCrmv = vetCrmv;
    }
}
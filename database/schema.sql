CREATE DATABASE IF NOT EXISTS vetcore_db;
USE vetcore_db;

-- Tutor (dono do animal)
CREATE TABLE tutor (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    cpf VARCHAR(14) UNIQUE NOT NULL,
    telefone VARCHAR(20),
    email VARCHAR(100)
);

-- Animal (paciente)
CREATE TABLE animal (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    especie VARCHAR(40) NOT NULL,
    raca VARCHAR(60),
    peso DECIMAL(5,2),
    data_nascimento DATE,
    tutor_id INT NOT NULL,
    FOREIGN KEY (tutor_id) REFERENCES tutor(id)
);

-- Veterinário
CREATE TABLE veterinario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    crmv VARCHAR(20) UNIQUE NOT NULL,
    especialidade VARCHAR(80)
);

-- Consulta
CREATE TABLE consulta (
    id INT AUTO_INCREMENT PRIMARY KEY,
    animal_id INT NOT NULL,
    veterinario_id INT NOT NULL,
    data_hora DATETIME NOT NULL,
    diagnostico TEXT,
    observacoes TEXT,
    status ENUM('agendada','realizada','cancelada') DEFAULT 'agendada',
    FOREIGN KEY (animal_id) REFERENCES animal(id),
    FOREIGN KEY (veterinario_id) REFERENCES veterinario(id)
);

-- Prescrição (medicamentos da consulta)
CREATE TABLE prescricao (
    id INT AUTO_INCREMENT PRIMARY KEY,
    consulta_id INT NOT NULL,
    medicamento VARCHAR(100) NOT NULL,
    posologia VARCHAR(200),
    duracao_dias INT,
    FOREIGN KEY (consulta_id) REFERENCES consulta(id)
);
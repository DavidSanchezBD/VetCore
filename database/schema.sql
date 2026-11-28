-- =====================================================================
--  VetCore 2.0 - banco vetcore_db (MySQL 8)
--
--  NAO e preciso rodar este arquivo: o servidor cria o banco e as tabelas
--  sozinho na primeira execucao (InicializadorBD le o mesmo script de dentro
--  do jar). Ele fica aqui para consulta e para quem quiser criar pelo Workbench.
--
--  As 5 tabelas do Projeto I continuam iguais (o banco antigo continua valendo).
--  Novas no Projeto II: usuario (login com senha) e mensagem_chat (chat da equipe).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS vetcore_db;
USE vetcore_db;

CREATE TABLE IF NOT EXISTS tutor (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    cpf VARCHAR(14) UNIQUE NOT NULL,
    telefone VARCHAR(20),
    email VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS animal (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    especie VARCHAR(40) NOT NULL,
    raca VARCHAR(60),
    peso DECIMAL(5,2),
    data_nascimento DATE,
    tutor_id INT NOT NULL,
    FOREIGN KEY (tutor_id) REFERENCES tutor(id)
);

CREATE TABLE IF NOT EXISTS veterinario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    crmv VARCHAR(20) UNIQUE NOT NULL,
    especialidade VARCHAR(80)
);

CREATE TABLE IF NOT EXISTS consulta (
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

CREATE TABLE IF NOT EXISTS prescricao (
    id INT AUTO_INCREMENT PRIMARY KEY,
    consulta_id INT NOT NULL,
    medicamento VARCHAR(100) NOT NULL,
    posologia VARCHAR(200),
    duracao_dias INT,
    FOREIGN KEY (consulta_id) REFERENCES consulta(id)
);

-- A senha nunca e gravada: so o hash PBKDF2 com sal (pbkdf2$iteracoes$sal$hash)
CREATE TABLE IF NOT EXISTS usuario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    login VARCHAR(40) UNIQUE NOT NULL,
    senha_hash VARCHAR(200) NOT NULL,
    perfil ENUM('ADMIN','VETERINARIO','RECEPCAO') NOT NULL DEFAULT 'RECEPCAO',
    veterinario_id INT NULL,
    ativo TINYINT(1) NOT NULL DEFAULT 1,
    tentativas_falhas INT NOT NULL DEFAULT 0,
    bloqueado_ate DATETIME NULL,
    ultimo_acesso DATETIME NULL,
    senha_alterada_em DATETIME NULL,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (veterinario_id) REFERENCES veterinario(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS mensagem_chat (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    texto VARCHAR(1000) NOT NULL,
    enviada_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
);

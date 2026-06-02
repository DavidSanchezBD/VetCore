# VetCore 🐾

O **VetCore** é um sistema desktop de gestão para clínicas veterinárias desenvolvido em Java, unindo modernidade, performance e robustez técnica. O projeto centraliza o controle de tutores, animais, veterinários, agendamentos de consultas e prescrições médicas em uma interface moderna e intuitiva.

Este software foi desenvolvido como projeto principal da disciplina **Linguagem de Programação I (ECM251)** do **Instituto Mauá de Tecnologia (IMT)**.

---

## 🎨 Interface e Experiência do Usuário (JavaFX Manual)

Diferente de interfaces tradicionais, o VetCore utiliza o **JavaFX** para proporcionar uma experiência de usuário fluida e responsiva, com estilos CSS embarcados e micro-animações interativas. 

> [!IMPORTANT]
> **Rigor Acadêmico (Regra 3.4):** Toda a interface gráfica foi **codificada manualmente em Java puro**. Em conformidade estrita com as restrições pedagógicas do **Prof. Calvetti**, não foi utilizado o *Scene Builder* nem geração automática de arquivos `.fxml`. Cada botão, painel, transição de tela e feedback visual (efeitos de hover, cursor dinâmico e animação mecânica de clique) foi construído por meio de código Java imperativo e propriedades do JavaFX.

---

## 🛠️ Stack Tecnológica

- **Linguagem:** Java (JDK 17+)
- **Interface Gráfica:** JavaFX (Construção 100% via código)
- **Estilização:** CSS inline e dinâmico via JavaFX
- **Banco de Dados:** MySQL 8.0+
- **Persistência de Dados:** JDBC (Java Database Connectivity)
- **Gerenciamento de Dependências:** Maven

---

## 📋 Módulos do Sistema

O sistema é dividido em quatro áreas principais acessíveis pelo menu lateral:

1. **Dashboard (Home)**: Tela de boas-vindas com o painel central dinâmico.
2. **Tutores (Clientes)**:
   - Cadastro de novos tutores (Nome, CPF, Telefone, E-mail).
   - Busca/Consulta de cadastro por CPF.
   - Alteração de dados cadastrais (com CPF protegido/travado para integridade).
   - Exclusão de tutor (com validação de integridade referencial no banco).
3. **Pacientes (Animais)**:
   - Cadastro de animais vinculados ao ID de um tutor (Nome, Espécie, Raça, Peso, Data de Nascimento).
   - Consulta de prontuário e histórico clínico por CPF do tutor.
   - Apresentação em formato de acordeão (*Accordion*) com ícones temáticos (🐶/🐱) conforme a espécie do paciente.
   - Registro de novas consultas em tempo real para cada animal.
   - Visualização do histórico detalhado de consultas (Data/Hora, Veterinário Responsável, Diagnóstico e Observações).
   - Prescrição de medicamentos associados a cada consulta (Medicamento, Posologia e Duração), permitindo adição e remoção inline.
   - Alteração de dados do paciente e exclusão segura.
4. **Corpo Clínico (Veterinários)**:
   - Cadastro de veterinários (Nome, CRMV, Especialidade).
   - Consulta detalhada por CRMV.
   - Alteração e atualização da ficha cadastral.
   - Exclusão de profissionais (protegida caso possuam consultas registradas).

---

## 🏗️ Arquitetura e Organização do Código

O projeto segue estritamente os padrões **MVC (Model-View-Controller)** e **DAO (Data Access Object)**, garantindo separação clara de responsabilidades, facilidade de manutenção e modularidade:

```
src/main/java/com/vetcore/
├── model/          # Entidades do sistema (Tutor, Animal, Veterinario, Consulta, Prescricao)
├── dao/            # Camada de Persistência (CRUD e queries SQL via JDBC)
├── view/           # Telas e componentes visuais do JavaFX codificados manualmente
├── util/           # Utilitários e gestão de conexão com banco de dados (ConexaoBD)
├── Main.java       # Ponto de entrada padrão da aplicação JavaFX
└── AppLauncher.java# Wrapper para inicialização livre de erros de classpath do JavaFX
```

---

## 🗄️ Modelo de Banco de Dados

O banco de dados relacional `vetcore_db` possui a seguinte estrutura de tabelas e relacionamentos:

| Tabela | Descrição | Relacionamentos / Chaves Estrangeiras |
| :--- | :--- | :--- |
| `tutor` | Cadastro dos donos dos animais | - |
| `animal` | Registro dos pacientes | `tutor_id` → `tutor(id)` (Muitos para Um) |
| `veterinario` | Cadastro dos médicos veterinários | - |
| `consulta` | Registro das consultas médicas | `animal_id` → `animal(id)`, `veterinario_id` → `veterinario(id)` |
| `prescricao` | Receitas e medicamentos da consulta | `consulta_id` → `consulta(id)` (Cascade/Exclusão via App) |

---

## 🚀 Como Executar o Projeto

### Pré-requisitos
- **Java JDK 17** ou superior instalado e configurado nas variáveis de ambiente.
- **Maven** instalado (ou integrado na IDE de preferência, como VS Code ou IntelliJ).
- **MySQL Server** (Porta padrão `3306`) ativo localmente.

### Passo a Passo

1. **Clonar o Repositório**:
   ```bash
   git clone https://github.com/DavidSanchezBD/VetCore.git
   cd VetCore
   ```

2. **Configurar o Banco de Dados**:
   - Execute o script SQL localizado em [database/schema.sql](file:///c:/Users/David/OneDrive/Documentos/GitHub/VetCore/database/schema.sql) no seu cliente MySQL de preferência (MySQL Workbench, DBeaver, prompt de comando, etc.).
   - Este script criará o banco `vetcore_db` e todas as tabelas necessárias.

3. **Ajustar as Credenciais do Banco**:
   - Abra a classe de conexão [ConexaoBD.java](file:///c:/Users/David/OneDrive/Documentos/GitHub/VetCore/src/main/java/com/vetcore/util/ConexaoBD.java).
   - Altere as constantes `USER` e `PASS` para corresponder ao seu usuário e senha local do MySQL:
     ```java
     private static final String USER = "seu_usuario";
     private static final String PASS = "sua_senha";
     ```

4. **Compilar e Executar a Aplicação**:
   Use o Maven para baixar as dependências e iniciar o ciclo de vida do JavaFX:
   ```bash
   mvn clean javafx:run
   ```

## 👥 Desenvolvedores

* **David Sanchez Bittencourt Daniel**
* **Mateus Yuji Ohira**
* **Kauã Bueno Marcatto Ortega**

# VetCore 🐾

O **VetCore** é um sistema de gestão para clínicas veterinárias desenvolvido em Java, focado na modernidade, performance e robustez técnica. O projeto centraliza o controle de tutores, animais, veterinários e agendamentos de consultas em uma interface desktop moderna e intuitiva.

Este software é o projeto principal da disciplina **Linguagem de Programação I (ECM251)** do **Instituto Mauá de Tecnologia (IMT)**.

## 🎨 Interface e Experiência do Usuário (JavaFX)

Diferente de interfaces tradicionais, o VetCore utiliza o **JavaFX** para proporcionar uma experiência de usuário rica, com suporte a estilos CSS e layouts fluidos. 

**Importante (Rigor Acadêmico):** Seguindo a especificação do projeto (Regra 3.4), toda a interface gráfica foi **codificada manualmente em Java puro**. Não utilizamos o *Scene Builder* nem geração automática de arquivos `.fxml`. Cada botão, painel e transição foi definido via código, demonstrando domínio total da biblioteca gráfica e conformidade com as restrições do Prof. Calvetti.

## 🛠️ Stack Tecnológica

- **Linguagem:** Java (JDK 17+)
- **Interface Gráfica:** JavaFX (Manual UI coding)
- **Estilização:** JavaFX CSS
- **Banco de Dados:** MySQL
- **Persistência:** JDBC (Java Database Connectivity)
- **Gerenciamento de Dependências:** Maven

## 🏗️ Arquitetura e Organização

O projeto segue os padrões **MVC (Model-View-Controller)** e **DAO (Data Access Object)** para garantir que a lógica de negócio, a interface e o acesso aos dados permaneçam independentes e organizados:

    src/main/java/com/vetcore/
    ├── model/          # Classes de entidade (Tutor, Animal, Veterinario, Consulta)
    ├── dao/            # Camada de persistência (CRUD via JDBC)
    ├── view/           # Telas e componentes JavaFX codificados manualmente
    ├── controller/     # Lógica de controle e eventos da interface
    └── util/           # Gestão de conexão (ConexaoBD) e utilitários

## 🚀 Como Executar

### Pré-requisitos
- JDK 17 ou superior.
- MySQL Server (Porta 3306).
- Maven instalado (ou integrado à sua IDE).

### Passo a Passo

1. Clone o repositório:

        git clone https://github.com/DavidSanchezBD/VetCore.git

2. Configure o Banco de Dados:
   - Execute o script SQL localizado em `/database/schema.sql`.
   - Ajuste as credenciais (usuário e senha) na classe `ConexaoBD.java`.

3. Compile e Rode:

        mvn clean javafx:run

## 👥 Desenvolvedores

- **David Sanchez Bittencourt Daniel**
- **Mateus Yuji Ohira**
- **Kauã Bueno Marcatto Ortega**

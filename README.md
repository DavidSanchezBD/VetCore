# VetCore 2.0

Sistema de gestão para clínicas veterinárias em **arquitetura cliente-servidor 100% Java (Java Swing + Java Sockets + JDBC/MySQL)**: agenda com grade de horários livres por veterinário, prontuário com histórico clínico, prescrições, chat da equipe em tempo real, controle de usuários por perfil, tema claro/escuro, 5 idiomas ao vivo e relatórios em texto.

Projeto da disciplina **Linguagens de Programação I (ECM251)** do **Instituto Mauá de Tecnologia**, Prof. Robson Calvetti.
O **Projeto I** evoluiu para o **Projeto II**: aplicativo **Cliente** e aplicativo **Servidor** separados, ambos **100% em Java 17 com interfaces Swing codificadas à mão** (sem GUI Builder), conversando por **Java Sockets cifrados**, reunindo todos os conteúdos vistos no semestre.

![Painel do VetCore Cliente (Java Swing)](docs/capturas/cliente-painel.png)

---

## Como funciona

```mermaid
graph LR
    C["VetCore Cliente<br/>(100% Java Swing + ImageIcon)"] <-->|"Socket TCP bidirecional<br/>RSA-2048 + AES-128 + CRC-8"| S["VetCore Servidor<br/>(Java, 1 thread por cliente,<br/>painel Swing ou --console)"]
    S <-->|"JDBC (mysql-connector-j)"| B[("MySQL 8<br/>vetcore_db")]
```

1. O **servidor** (`vetcore-servidor`) escuta em uma porta TCP (padrão `5050`). Cada cliente conectado ganha uma **thread** própria (`AtendenteCliente`). Ele é o único aplicativo que conversa com o **MySQL** via **JDBC**.
2. O **cliente** (`vetcore-cliente`) abre a interface desktop **100% em Java Swing** (`TelaPrincipalCliente`), realiza o **aperto de mão criptografado** (recebe a chave pública **RSA-2048** do servidor, gera uma chave de sessão **AES-128** e envia cifrada com OAEP) e troca todas as mensagens cifradas em AES-128-CBC com IV aleatório e **CRC-8** de integridade.
3. Eventos do servidor (mensagens do chat da equipe, avisos do administrador, usuários online e atualizações em tempo real de cadastros/agenda) chegam instantaneamente em todos os clientes abertos.

---

## Requisitos do Projeto II

Mapa detalhado com arquivo e classe de cada item: **[REQUISITOS.md](REQUISITOS.md)**.

| Item | Onde está |
|---|---|
| 3.1 Java no cliente e no servidor | `vetcore-comum`, `vetcore-cliente` e `vetcore-servidor` (100% Java 17) |
| 3.2 / 3.6 MySQL via JDBC | `ConexaoBD`, `InicializadorBD`, 8 DAOs em `servidor/dao` |
| 3.3 / 3.4 / 3.5 Execução distribuída | Cliente local, Servidor local ou remoto (`--console`), MySQL configurável |
| 3.7 / 3.8 GUI codificada à mão | Cliente Swing completo (`cliente/ui/*`) e painel do servidor (`TelaServidor`, `DialogoBanco`), sem GUI Builder |
| 3.9 `JTable`, `JComboBox`, `JMenu`, diálogos | Em ambos os aplicativos (`TelaServidor` e `TelaPrincipalCliente` + módulos) |
| 3.10 Ícones, senhas e datas (TP14) | `Icones` (25 `ImageIcon` PNG), `JPasswordField` + `Senhas` (PBKDF2, bloqueio, força), `Datas` (`java.time` + `DateFormat`/`Locale`) |
| 3.11 Internacionalização (5 idiomas) | `Idioma`, `IdiomaCliente` e `Relatorios` com `Locale` + `ResourceBundle` (`pt_BR`, `en_US`, `es_ES`, `fr_FR`, `it_IT`) |
| 3.12 Arquivos texto | Configuração (`servidor.txt`), auditoria diária, preferências (`~/.vetcore/cliente.txt`) e relatórios `.txt` |
| 3.13 Criptografia | `CryptoRSA` (RSA-2048 OAEP), `CryptoAES` (AES-128-CBC + IV aleatório), `Checksum` (soma/complemento de 2 e CRC-8) |
| 3.14 Sockets + threads | `ServidorVetCore`, `AtendenteCliente`, `ConexaoServidor`, `CanalSeguro` (bidirecional + push) |
| Extra: TDD com JUnit 5 (TP18/19) | 32 testes unitários nos três módulos (`mvn test`) |

---

## Segurança (resumo)

- **Senhas:** armazenadas com **PBKDF2-HMAC-SHA256** (120.000 iterações e sal aleatório de 16 bytes) e leitura em `char[]` zerado da memória (`JPasswordField`).
- **Proteção contra força bruta:** 5 tentativas incorretas bloqueiam a conta por 5 minutos, com atraso progressivo por erro.
- **Canal de rede cifrado:** aperto de mão **RSA-2048 (OAEP-SHA256)** seguido de sessão **AES-128-CBC** com IV aleatório por mensagem, **CRC-8** de integridade e `ObjectInputFilter` contra desserialização arbitrária.
- **Controle de acesso (RBAC):** permissões por perfil (`ADMIN`, `VETERINARIO`, `RECEPCAO`) validadas no servidor e registradas na auditoria diária (`logs/auditoria-AAAA-MM-DD.txt`).
- **Configuração segura:** a senha do MySQL é salva cifrada com AES em `dist/config/servidor.txt`.

---

## Como rodar

**Pré-requisitos:** apenas **Java 17+** e **MySQL 8** rodando. Não é preciso criar o banco manualmente: o servidor cria `vetcore_db`, as tabelas e os dados de demonstração na primeira execução.

1. **Servidor:** dê dois cliques em `iniciar-servidor.bat` (ou `java -jar dist/VetCore-Servidor.jar`).
   Na primeira execução, se não conectar ao MySQL com os padrões, abra **Banco de dados → Configurar conexão** e informe usuário e senha. A senha é gravada **cifrada com AES** em `dist/config/servidor.txt`.
2. **Cliente:** dê dois cliques em `iniciar-cliente.bat` (ou `java -jar dist/VetCore-Cliente.jar`), informe o host/porta do servidor (padrão `localhost:5050`), clique em **Conectar** e entre com um dos usuários de demonstração:

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `Admin@2026` | Administrador (todos os módulos, inclusive Usuários e Veterinários) |
| `kaua` | `Vet@2026` | Veterinário (atendimento clínico, diagnóstico e prescrições) |
| `david` | `Vet@2026` | Veterinário |
| `mateus` | `Vet@2026` | Recepção (cadastros e agenda, sem diagnóstico/prescrição) |

**Servidor sem janela (VM ou nuvem):** `java -jar dist/VetCore-Servidor.jar --console --porta=5050`

### Compilar e testar do zero

Execute `compilar.bat` (ou `mvn -B clean package` na raiz). O Maven compila os três módulos, executa todos os **32 testes JUnit 5** e gera `dist/VetCore-Servidor.jar` e `dist/VetCore-Cliente.jar`.

---

## Capturas de tela

| Login e handshake cifrado | Agenda com filtros e cores |
|---|---|
| ![Login](docs/capturas/cliente-login.png) | ![Agenda](docs/capturas/cliente-agenda.png) |

| Tema claro (Pacientes) | Troca de idioma ao vivo (English) |
|---|---|
| ![Tema claro](docs/capturas/cliente-pacientes-claro.png) | ![Idioma inglês](docs/capturas/cliente-tutores-en.png) |

| Chat da equipe em tempo real | Painel do Servidor (clientes conectados) |
|---|---|
| ![Chat](docs/capturas/cliente-chat.png) | ![Servidor clientes](docs/capturas/servidor-clientes.png) |

| Painel do Servidor — Auditoria em italiano (`it_IT`) |
|---|
| ![Auditoria em italiano](docs/capturas/servidor-auditoria-it.png) |

---

## Organização

```
VetCore/
├── vetcore-comum/       Protocolo (Mensagem), CanalSeguro, CryptoRSA, CryptoAES, Checksum, Icones (25 PNGs) + testes
├── vetcore-servidor/    ServidorApp, ServidorVetCore, AtendenteCliente, Despachante (31 comandos),
│                        DAOs (JDBC), modelo, Senhas, Datas, Relatorios (5 idiomas), Auditoria, TelaServidor (Swing)
├── vetcore-cliente/     ClienteApp, ConexaoServidor, IdiomaCliente (5 idiomas), Preferencias, Exportador,
│                        ui/ (TelaPrincipalCliente + 8 módulos + diálogos + Tema Claro/Escuro)
├── database/schema.sql  Esquema do banco MySQL (7 tabelas)
├── dist/                VetCore-Servidor.jar e VetCore-Cliente.jar prontos
├── docs/capturas/       Capturas das telas do sistema
├── README.md            Documentação principal do repositório
├── REQUISITOS.md        Mapa completo de atendimento aos requisitos (3.1 a 3.14 + TDD)
└── MUDANCAS.md          Resumo da evolução Projeto I → Projeto II
```

## Desenvolvedores

- **David Sanchez Bittencourt Daniel**
- **Kauã Bueno Marcatto Ortega**
- **Mateus Yuji Ohira**

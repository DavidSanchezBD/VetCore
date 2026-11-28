# VetCore 2.0 🐾

Sistema de gestão para clínicas veterinárias em **arquitetura cliente-servidor**: agenda com horários livres de cada veterinário, prontuário com linha do tempo, prescrições, chat da equipe em tempo real, controle de usuários e relatórios em texto.

Projeto da disciplina **Linguagem de Programação I (ECM251)** do **Instituto Mauá de Tecnologia**, Prof. Calvetti.
O **Projeto I** (JavaFX + MySQL) virou o **Projeto II**: cliente e servidor separados, conversando por **Java Sockets cifrados**, com tudo o que vimos no semestre.

![Painel](docs/capturas/web-painel.jpg)

---

## Como funciona

```mermaid
graph LR
    N["Navegador<br/>(interface React)"] -- "HTTP local<br/>127.0.0.1" --> C["VetCore Cliente<br/>(Java + Swing)"]
    C -- "Socket TCP<br/>RSA-2048 + AES-128 + CRC-8" --> S["VetCore Servidor<br/>(Java, 1 thread por cliente,<br/>painel Swing)"]
    S -- "JDBC" --> B[("MySQL<br/>vetcore_db")]
```

1. O **servidor** (Java) fica escutando numa porta (padrão 5050). Cada cliente que conecta ganha uma **thread** própria. Ele é o único que fala com o **MySQL**, via **JDBC**.
2. O **cliente** (Java) abre uma janela Swing, conecta no servidor e faz o **aperto de mão criptografado**: recebe a chave pública **RSA** do servidor, sorteia uma chave **AES** de sessão e manda cifrada. A partir daí toda mensagem vai cifrada em AES, com um byte de **CRC-8** para detectar corrupção.
3. Para a tela, o cliente sobe uma **ponte HTTP local** (só `127.0.0.1`) e abre a interface no navegador em modo aplicativo. A interface é **React**; todo pedido dela passa pelo cliente Java e segue pelo socket.
4. Eventos do servidor (mensagem de chat, aviso do administrador, "alguém alterou um tutor") chegam em **tempo real** em todos os clientes abertos.

---

## Requisitos do Projeto II

Mapa completo, com arquivo e classe de cada item: **[REQUISITOS.md](REQUISITOS.md)**.

| Item | Onde está |
|---|---|
| 3.1 Java no cliente e no servidor | `vetcore-cliente` e `vetcore-servidor` |
| 3.2 / 3.6 MySQL via JDBC | `ConexaoBD`, DAOs em `servidor/dao` |
| 3.7 / 3.8 GUI codificada à mão | `TelaServidor`, `TelaCliente`, `DialogoBanco` (Swing, sem GUI Builder) + interface web |
| 3.9 JTable, JComboBox, JMenu, diálogos | painel do servidor (`TelaServidor`) |
| 3.10 Senhas e datas | `Senhas` (PBKDF2, bloqueio, regras), `Datas` (agenda, idade, `Period`) |
| 3.11 Internacionalização (5 idiomas) | `Idioma` / `IdiomaCliente` + `ResourceBundle` pt_BR, en_US, es_ES, fr_FR, it_IT |
| 3.12 Arquivos texto | configuração, auditoria diária, preferências, relatórios `.txt` |
| 3.13 Criptografia | `CryptoRSA`, `CryptoAES`, `Checksum` (CRC-8) |
| 3.14 Sockets + threads | `ServidorVetCore`, `AtendenteCliente`, `ConexaoServidor`, `CanalSeguro` |
| Extra: TDD (aula 19) | 30 testes JUnit 5 nos três módulos |

---

## Como rodar

**Pré-requisitos:** Java 17 ou mais novo e MySQL 8 rodando. Não precisa criar o banco: o servidor cria o `vetcore_db`, as tabelas e dados de demonstração na primeira vez.

1. **Servidor:** dê dois cliques em `iniciar-servidor.bat` (ou `java -jar dist/VetCore-Servidor.jar`).
   Na primeira vez ele avisa que não conectou no MySQL e abre a tela **Banco de dados → Configurar conexão** para você digitar usuário e senha. A senha é gravada **cifrada com AES** em `dist/config/servidor.txt`.
2. **Cliente:** dê dois cliques em `iniciar-cliente.bat` (ou `java -jar dist/VetCore-Cliente.jar`), confira o endereço do servidor e clique em **Conectar e abrir**.
   Em outro computador da rede, troque `localhost` pelo IP da máquina do servidor.
3. Entre com um dos usuários de demonstração:

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `Admin@2026` | Administrador (tudo, inclusive usuários) |
| `kaua` | `Vet@2026` | Veterinário (diagnóstico e receitas) |
| `david` | `Vet@2026` | Veterinário |
| `mateus` | `Vet@2026` | Recepção (cadastros e agenda) |

> Troque a senha do `admin` em **Configurações** depois do primeiro acesso. Para ver o tempo real, abra dois clientes (um como `mateus`, outro como `kaua`) e mande uma mensagem no **Chat da equipe**.

**Servidor sem janela (nuvem ou máquina virtual):** `java -jar VetCore-Servidor.jar --console --porta=5050`

### Compilar do zero

`compilar.bat` faz tudo: build da interface (`npm run build`), compila os três módulos com Maven, roda os testes e gera os jars em `dist/`.
Manualmente: `cd frontend && npm install && npm run build`, depois `mvn package` na raiz.

---

## Organização

```
VetCore/
├── vetcore-comum/       protocolo (Mensagem), CanalSeguro, CryptoRSA, CryptoAES, Checksum + testes
├── vetcore-servidor/    ServidorApp, rede (ServidorVetCore, AtendenteCliente), Despachante,
│                        DAOs (JDBC), modelo, Senhas, Datas, Auditoria, painel Swing, i18n
├── vetcore-cliente/     ClienteApp, TelaCliente (Swing), ConexaoServidor, PonteHttp, Json,
│                        Preferencias, Exportador, i18n (textos da interface nos 5 idiomas)
├── frontend/            código da interface React (Vite); o build vai para dentro do cliente
├── database/schema.sql  esquema do banco (o servidor aplica sozinho)
├── dist/                VetCore-Servidor.jar e VetCore-Cliente.jar prontos
└── docs/capturas/       telas do sistema
```

O antigo `src/` (JavaFX do Projeto I) não faz parte do build novo e pode ser apagado; ele continua no histórico do git.

## Segurança (resumo)

- Senhas com **PBKDF2-HMAC-SHA256** (120 mil iterações, sal aleatório). O banco nunca guarda a senha.
- **5 tentativas erradas** bloqueiam a conta por 5 minutos; cada erro também atrasa a resposta.
- Canal **RSA-2048 (OAEP) + AES-128-CBC** com IV aleatório por mensagem, **CRC-8** por quadro e filtro de desserialização (só classes conhecidas).
- A ponte local só aceita `127.0.0.1`, confere o cabeçalho `Host` e exige `X-VetCore` (bloqueia CSRF e DNS rebinding).
- Perfis com permissões diferentes, conferidas no servidor. Tudo fica registrado na auditoria (`logs/auditoria-AAAA-MM-DD.txt`).

## Desenvolvedores

- **David Sanchez Bittencourt Daniel**
- **Kauã Bueno Marcatto Ortega**
- **Mateus Yuji Ohira**

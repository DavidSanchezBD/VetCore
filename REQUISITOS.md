# VetCore 2.0: onde cada requisito do Projeto II está

Especificação: *IMT 2026 ECM251 TP19x Projeto II* (Prof. Calvetti). Caminhos relativos à raiz do repositório.
`S` = `vetcore-servidor/src/main/java/com/vetcore/servidor`, `C` = `vetcore-cliente/src/main/java/com/vetcore/cliente`, `M` = `vetcore-comum/src/main/java/com/vetcore/comum`.

## 3.1 Java no cliente e no servidor (100% Java puro)
- Servidor: `S/ServidorApp.java`, gera `dist/VetCore-Servidor.jar`.
- Cliente: `C/ClienteApp.java`, gera `dist/VetCore-Cliente.jar`.
- Código compartilhado (protocolo, criptografia e ícones PNG): módulo `vetcore-comum`.
- Sem dependência de navegador, Node.js ou frameworks externos de interface.

## 3.2 e 3.6 MySQL via driver JDBC
- Driver `mysql-connector-j 8.4.0` exclusivamente no `vetcore-servidor/pom.xml` (o cliente nunca acessa o banco diretamente).
- `S/bd/ConexaoBD.java`: `DriverManager.getConnection` com dados do arquivo de configuração.
- `S/bd/InicializadorBD.java`: lê `db/schema.sql` com `Scanner` (try-with-resources) e inicializa tabelas e dados de demonstração.
- 8 DAOs com `PreparedStatement` em `S/dao/` (`TutorDAO`, `AnimalDAO`, `VeterinarioDAO`, `ConsultaDAO`, `PrescricaoDAO`, `UsuarioDAO`, `ChatDAO`, `PainelDAO`) e transações em `AnimalDAO.excluir` e `ConsultaDAO.excluir`.

## 3.3, 3.4 e 3.5 Onde cada parte roda
- Cliente: máquina local (`dist/VetCore-Cliente.jar`), conectável a qualquer IP/porta.
- Servidor: mesma máquina ou outra máquina/VM/nuvem (`java -jar dist/VetCore-Servidor.jar --console --porta=5050`).
- MySQL: local ou remoto; configurável em **Banco de dados → Configurar conexão** (`DialogoBanco`).

## 3.7 e 3.8 Interface gráfica codificada à mão (sem GUI Builder)
- **Cliente (100% Java Swing codificado à mão):** `C/ui/TelaPrincipalCliente.java`, `PainelLogin.java`, `PainelInicio.java` (com gráficos 2D em `Graphics2D`), `PainelAgenda.java`, `DialogoNovaConsulta.java`, `DialogoAtendimento.java`, `PainelPacientes.java`, `PainelTutores.java`, `PainelVeterinarios.java`, `PainelChat.java`, `PainelUsuarios.java`, `PainelConfiguracoes.java`, `Tema.java`.
- **Servidor (100% Java Swing codificado à mão):** `S/gui/TelaServidor.java`, `S/gui/DialogoBanco.java`.
- Layouts usados: `BorderLayout`, `GridLayout`, `GridBagLayout`, `FlowLayout`, `BoxLayout`, `CardLayout`, `JTabbedPane`, `JScrollPane`.

## 3.9 JTable, JComboBox, JMenu e diálogos
Presentes tanto no **Servidor** quanto no **Cliente**:
- **JTable** com `AbstractTableModel` próprio: `TelaServidor` (clientes conectados e auditoria), `PainelInicio` (próximas consultas), `PainelAgenda` (consultas com renderizador colorido), `DialogoAtendimento` (prescrições), `PainelPacientes` (animais e histórico do prontuário), `PainelTutores`, `PainelVeterinarios` e `PainelUsuarios`.
- **JComboBox**: idioma nos 5 idiomas (`TelaServidor`, `PainelLogin`, `PainelConfiguracoes`), filtro de auditoria (`TelaServidor`), filtros de status/veterinário (`PainelAgenda`), espécie (`PainelPacientes`) e cadastros.
- **JMenu**: `JMenuBar`, `JMenu`, `JMenuItem`, `JRadioButtonMenuItem` com mnemônicos e aceleradores (`Ctrl+Q`, `Ctrl+T`, `F5`, `Ctrl+I`, `Ctrl+P`, `Ctrl+M`, `Ctrl+E`) em `TelaServidor` e `TelaPrincipalCliente`.
- **Diálogos**: `JOptionPane` (confirmação, aviso, entrada, erro, opção), `JDialog` modais próprios (`DialogoBanco`, `DialogoNovaConsulta`, `DialogoAtendimento`, formulários CRUD e prontuário) e `JFileChooser` (`TelaServidor.exportarLog`).

## 3.10 Ícones, senhas e datas (TP14)
- **Ícones (`ImageIcon`):** `M/ui/Icones.java` carrega 25 arquivos PNG em `vetcore-comum/src/main/resources/icones/` via `getResource` para `setIconImage`, menus, barra lateral, abas, botões e diálogos em ambos os aplicativos.
- **Senhas:** `JPasswordField` com leitura em `char[]` zerado da memória em `DialogoBanco`, `PainelLogin` (com alerta de Caps Lock e mostrar/ocultar), `PainelConfiguracoes` (com `JProgressBar` de força) e `PainelUsuarios`; hash **PBKDF2-HMAC-SHA256** com sal aleatório, comparação constante (`MessageDigest.isEqual`), política de senha forte, senha temporária e bloqueio por 5 minutos após 5 erros (`S/seguranca/Senhas.java` e `Despachante.login`).
- **Datas:** `S/util/Datas.java` (`LocalDate`, `LocalDateTime`, `Period.between`, `ChronoUnit`, `Duration`, `DateTimeFormatter` + `FormatStyle` + `Locale` e `DateFormat.getDateTimeInstance` + `Locale`). Regras de expediente (seg–sex 8h–18h, sáb 8h–12h, fechado domingo, slots de 30 min, sem passado, até 1 ano).

## 3.11 Internacionalização em 5 idiomas
Português (BR), inglês (EUA), espanhol (Espanha), francês (França) e italiano (Itália), com `Locale` + `ResourceBundle`:
- Painel do servidor: `S/Idioma.java` + `vetcore-servidor/src/main/resources/i18n/servidor_*.properties` (troca ao vivo, incluindo datas localizadas na tabela de clientes).
- Cliente Swing: `C/IdiomaCliente.java` + `vetcore-cliente/src/main/resources/i18n/cliente_*.properties` (troca ao vivo em todas as telas, menus, tabelas e datas).
- Relatórios `.txt`: `S/servico/Relatorios.java` + `vetcore-servidor/src/main/resources/i18n/relatorios_*.properties` (os arquivos exportados seguem o idioma ativo no cliente).
- Testes garantindo paridade das chaves nos 5 idiomas nos 3 conjuntos de bundles (`RegrasTest` e `ClienteTest`).

## 3.12 Arquivos texto
- Configuração do servidor `config/servidor.txt`: `Scanner` / `Formatter` (`S/Configuracao.java`).
- Auditoria diária `logs/auditoria-AAAA-MM-DD.txt`: `Formatter` (append) / `Scanner` (`S/log/Auditoria.java`).
- Script do banco `db/schema.sql`: lido com `Scanner` (`InicializadorBD`).
- Exportação filtrada da auditoria (`TelaServidor.exportarLog` com `JFileChooser` + `Formatter`).
- Preferências do cliente `~/.vetcore/cliente.txt`: `Scanner` / `Formatter` (`C/Preferencias.java`).
- Relatórios `.txt` (agenda do dia, tutores, prontuário, receita) gerados com `Formatter` no servidor (`Relatorios.java`) e gravados no cliente em `Documentos/VetCore` (`Exportador.java`).

## 3.13 Criptografia
- `M/cripto/CryptoRSA.java`: RSA-2048 (OAEP) com persistência das chaves via `ObjectOutputStream`/`ObjectInputStream`.
- `M/cripto/CryptoAES.java`: AES-128-CBC com IV aleatório por mensagem; usado na sessão do socket e para cifrar a senha do MySQL em `config/servidor.txt`.
- `M/cripto/Checksum.java`: soma com complemento de 2 e CRC-8 (anexado e validado em cada quadro do socket).
- `M/rede/CanalSeguro.java`: handshake RSA → AES e `ObjectInputFilter` contra desserialização arbitrária.

## 3.14 Sockets e threads
- Servidor multicliente: `S/rede/ServidorVetCore.java` (thread de `accept()`) e `S/rede/AtendenteCliente.java` (uma thread por cliente, `CopyOnWriteArrayList`).
- Comunicação bidirecional com eventos push (`EV_CHAT`, `EV_AVISO`, `EV_DADOS`, `EV_PRESENCA`, `EV_DESCONECTAR`).
- Cliente: `C/rede/ConexaoServidor.java` (thread leitora + `CompletableFuture` em `ConcurrentHashMap`), `SwingWorker` nas requisições e `SwingUtilities.invokeLater` para atualizar a UI.

## Extra: TDD com JUnit 5 (TP18/19)
Testes nos 3 módulos: `ChecksumTest`, `CryptoTest`, `CanalSeguroTest`, `IconesTest`, `RegrasTest` e `ClienteTest`. Rodam com `mvn test` ou `compilar.bat`.

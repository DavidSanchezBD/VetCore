# VetCore 2.0: onde cada requisito do Projeto II está

Especificação: *IMT 2026 ECM251 TP19x Projeto II* (Prof. Calvetti). Caminhos relativos à raiz do repositório.
`S` = `vetcore-servidor/src/main/java/com/vetcore/servidor`, `C` = `vetcore-cliente/src/main/java/com/vetcore/cliente`, `M` = `vetcore-comum/src/main/java/com/vetcore/comum`.

## 3.1 Java no cliente e no servidor
- Servidor: `S/ServidorApp.java` (ponto de entrada), gera `dist/VetCore-Servidor.jar`.
- Cliente: `C/ClienteApp.java`, gera `dist/VetCore-Cliente.jar`.
- Código compartilhado (protocolo e criptografia): módulo `vetcore-comum`.
- A interface visual roda no navegador (React), mas **toda** comunicação com o servidor passa pelo aplicativo cliente Java (`C/web/PonteHttp.java` → `C/rede/ConexaoServidor.java` → socket).

## 3.2 e 3.6 MySQL via driver JDBC
- Driver `mysql-connector-j 8.4.0` (só no `vetcore-servidor/pom.xml`; o cliente nunca acessa o banco).
- `S/bd/ConexaoBD.java`: `DriverManager.getConnection` com dados do arquivo de configuração.
- `S/bd/InicializadorBD.java`: lê `db/schema.sql` e cria as tabelas na primeira execução.
- DAOs com `PreparedStatement` em `S/dao/` (`TutorDAO`, `AnimalDAO`, `VeterinarioDAO`, `ConsultaDAO`, `PrescricaoDAO`, `UsuarioDAO`, `ChatDAO`, `PainelDAO`).
- Transações com `setAutoCommit(false)` / `commit` / `rollback`: `AnimalDAO.excluir`, `ConsultaDAO.excluir`.

## 3.3, 3.4 e 3.5 Onde cada parte roda
- Cliente: máquina local (laboratório ou notebook).
- Servidor: mesma máquina ou outra da rede. Modo sem janela para máquina virtual ou nuvem: `java -jar VetCore-Servidor.jar --console`.
- MySQL: qualquer máquina; host, porta, banco e usuário são configuráveis em **Banco de dados → Configurar conexão**.

## 3.7 e 3.8 Interface gráfica codificada à mão
- Swing escrito à mão, sem GUI Builder: `S/gui/TelaServidor.java`, `S/gui/DialogoBanco.java`, `C/TelaCliente.java`.
- Layouts usados: `BorderLayout`, `GridLayout`, `FlowLayout`, `JTabbedPane`, `JScrollPane`.
- Interface web codificada pelo grupo em React (`frontend/src`), sem gerador de telas.

## 3.9 JTable, JComboBox, JMenu e diálogos
Tudo em `S/gui/TelaServidor.java`:
- **JTable** com `AbstractTableModel` próprio: clientes conectados (`ModeloClientes`) e auditoria (`ModeloLog`, com ordenação e renderizador colorido).
- **JComboBox**: idioma (com renderizador mostrando o nome do idioma) e filtro do log por tipo.
- **JMenu**: Servidor, Banco de dados, Clientes, Relatórios, Idioma (`JRadioButtonMenuItem`), Ajuda; atalhos `Ctrl+I`, `Ctrl+P`, `Ctrl+M`, `Ctrl+E`, `Ctrl+Q` e mnemônicos.
- **Diálogos**: `JOptionPane` de confirmação (parar, sair, desconectar), de entrada (aviso para todos), de mensagem (sobre, erros); `JDialog` modal próprio (`DialogoBanco`); `JFileChooser` (exportar auditoria).
- No cliente: `JMenu`, `JComboBox` de idioma e `JOptionPane` em `C/TelaCliente.java`.

## 3.10 Senhas e datas
**Senhas** (`S/seguranca/Senhas.java`):
- `JPasswordField` no `DialogoBanco` (a senha é lida como `char[]` e apagada da memória depois).
- Hash **PBKDF2-HMAC-SHA256** com sal aleatório; comparação em tempo constante.
- Regras de senha forte, senha temporária aleatória, troca de senha, aviso de senha com mais de 90 dias.
- Bloqueio da conta por 5 minutos após 5 erros (`Despachante.login`).

**Datas** (`S/util/Datas.java`, API `java.time`):
- Regras da agenda: sem passado, sem domingo, expediente seg a sex 8h às 18h e sáb 8h às 12h, horários de 30 em 30 minutos, até 1 ano à frente.
- Idade do animal com `Period.between`; dias até o aniversário com `ChronoUnit`.
- `DateTimeFormatter` com padrões e com `FormatStyle` + `Locale`; `Duration` para "tempo no ar" no painel (`javax.swing.Timer`).
- Testes em `vetcore-servidor/src/test/.../RegrasTest.java`.

## 3.11 Internacionalização em 5 idiomas
Português (BR), inglês (EUA), espanhol (Espanha), francês (França) e italiano (Itália), com `Locale` + `ResourceBundle`:
- Painel do servidor: `S/Idioma.java` + `vetcore-servidor/src/main/resources/i18n/servidor_*.properties` (troca ao vivo pelo menu ou pelo JComboBox).
- Cliente e interface web: `C/IdiomaCliente.java` + `vetcore-cliente/src/main/resources/i18n/web_*.properties`. A ponte transforma o ResourceBundle em JSON (`/api/i18n`); datas e números seguem o idioma.
- Teste que garante as mesmas chaves nos 5 idiomas: `ClienteTest.cincoIdiomasComAsMesmasChaves`.

## 3.12 Arquivos texto
- Configuração do servidor `config/servidor.txt`: leitura com `Scanner`, gravação com `Formatter` (`S/Configuracao.java`).
- Auditoria diária `logs/auditoria-AAAA-MM-DD.txt` (`S/log/Auditoria.java`), relida com `Scanner` quando o painel abre.
- Script do banco lido de `db/schema.sql` com `Scanner` (`InicializadorBD`).
- Exportação da auditoria filtrada (`TelaServidor.exportarLog`).
- Preferências do cliente `~/.vetcore/cliente.txt` (`C/Preferencias.java`).
- Relatórios `.txt` (agenda do dia, tutores, prontuário, receita) montados com `Formatter` no servidor (`S/servico/Relatorios.java`) e gravados no cliente em `Documentos/VetCore` (`C/Exportador.java`).

## 3.13 Criptografia
- `M/cripto/CryptoRSA.java`: par RSA-2048 do servidor, gravado e lido com `ObjectOutputStream` (como na aula 17); cifra a chave de sessão.
- `M/cripto/CryptoAES.java`: AES-128-CBC com IV aleatório por mensagem; também cifra a senha do MySQL no arquivo de configuração.
- `M/cripto/Checksum.java`: checksum por soma e complemento de 2 e CRC-8 (aula 18); cada quadro do socket leva CRC-8.
- `M/rede/CanalSeguro.java`: aperto de mão RSA → AES e filtro de desserialização.
- Senhas com PBKDF2 (`Senhas`). Testes em `vetcore-comum/src/test`.

## 3.14 Sockets e threads
- Servidor multicliente: `S/rede/ServidorVetCore.java` (thread do `accept()`) e `S/rede/AtendenteCliente.java` (uma thread por cliente).
- Lista de clientes em `CopyOnWriteArrayList` (resolve a `ConcurrentModificationException` vista no chat da aula 23).
- Comunicação **bidirecional**: requisição/resposta e eventos empurrados pelo servidor (chat, avisos, presença, "dados alterados").
- Cliente: `C/rede/ConexaoServidor.java` com **thread leitora** e `CompletableFuture` por requisição em `ConcurrentHashMap`.
- `SwingWorker` para conectar sem travar a janela; `SwingUtilities.invokeLater` para atualizar a tela a partir de outras threads.
- Teste com socket de verdade: `CanalSeguroTest`.

## Extra: TDD com JUnit 5 (aula 19)
30 testes: `ChecksumTest`, `CryptoTest`, `CanalSeguroTest` (comum), `RegrasTest` (servidor), `ClienteTest` (cliente). Rodam com `mvn test` ou no `compilar.bat`.

---

## Roteiro rápido para a demonstração

1. Abrir o servidor: mostrar o painel, a chave RSA e o MySQL conectado.
2. Abrir dois clientes (dois computadores ou duas janelas): logar como `mateus` e como `kaua`. Os dois aparecem na JTable de clientes do servidor.
3. Errar a senha 5 vezes com o `david`: conta bloqueada e tudo registrado na aba Auditoria (filtrar por "Segurança").
4. Mateus agenda uma consulta (grade de horários livres); na tela do Kauã aparece o aviso em tempo real.
5. Kauã abre o atendimento, escreve diagnóstico, prescreve e finaliza; exporta a receita `.txt`.
6. Chat da equipe entre as duas; no servidor, **Clientes → Aviso para todos** aparece nas duas telas.
7. Trocar o idioma no servidor (menu Idioma) e na interface (5 idiomas).
8. Mostrar `config/servidor.txt` com a senha do banco cifrada e o arquivo de auditoria do dia.

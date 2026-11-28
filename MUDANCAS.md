# O que mudou do Projeto I para o Projeto II

David, este arquivo resume o que entrou neste commit, para você não precisar ler o diff inteiro.
O passo a passo para rodar está no [README.md](README.md), e o mapa de cada requisito, com arquivo e classe, está no [REQUISITOS.md](REQUISITOS.md).

## Resumo

O VetCore deixou de ser um aplicativo JavaFX que falava direto com o MySQL. Agora são dois programas Java:

- **Servidor:** o único que acessa o MySQL. Atende cada cliente numa thread e tem um painel em Swing.
- **Cliente:** conecta no servidor por um socket cifrado e abre a interface no navegador.

A interface nova é em React, mas não fala com o servidor sozinha. Ela chama uma ponte HTTP local, que só escuta em `127.0.0.1`, e é o cliente Java quem leva cada pedido pelo socket.

```mermaid
graph LR
    N["Navegador (React)"] -- "HTTP 127.0.0.1" --> C["Cliente Java + Swing"]
    C -- "Socket TCP: RSA-2048, AES-128, CRC-8" --> S["Servidor Java + Swing"]
    S -- "JDBC" --> B[("MySQL vetcore_db")]
```

## Estrutura nova

| Pasta | O que tem |
|---|---|
| `vetcore-comum/` | Protocolo, `Mensagem`, `CanalSeguro`, `CryptoRSA`, `CryptoAES` e `Checksum` (CRC-8), usados pelos dois lados |
| `vetcore-servidor/` | `ServidorVetCore` e `AtendenteCliente` (uma thread por cliente), `Despachante` com os 31 comandos, DAOs, `Senhas`, `Datas`, `Auditoria`, `Idioma` e o painel `TelaServidor` |
| `vetcore-cliente/` | `ConexaoServidor`, `PonteHttp`, `TelaCliente` (janela Swing), `Preferencias` e `Exportador` |
| `frontend/` | Código da interface React (Vite). O build vai para `vetcore-cliente/src/main/resources/web` |
| `dist/` | `VetCore-Servidor.jar` e `VetCore-Cliente.jar` já compilados |
| `docs/capturas/` | Capturas de tela usadas no README, na documentação e nos slides |

O `pom.xml` da raiz agora é um projeto Maven com os três módulos. O `compilar.bat` refaz a interface e os dois jars e roda os testes.

## Requisitos do Projeto II

- **3.1 Java nos dois lados:** cliente e servidor em Java 17.
- **3.2 e 3.6 MySQL via JDBC:** só o servidor acessa o banco. Ele cria o `vetcore_db` e os dados de demonstração na primeira vez.
- **3.7 e 3.8 GUI feita à mão:** painel do servidor, janela do cliente e diálogo do banco em Swing, sem GUI Builder.
- **3.9 Componentes:** `JTable` para clientes conectados e auditoria, `JComboBox`, `JMenu` com atalhos, `JOptionPane`, `JDialog` e `JFileChooser`.
- **3.10 Senhas e datas:** hash PBKDF2 com sal. A conta fica bloqueada por 5 minutos depois de 5 senhas erradas, com regras de senha forte e senha temporária. A agenda usa `java.time`.
- **3.11 Idiomas:** português, inglês, espanhol, francês e italiano, trocados com o programa aberto.
- **3.12 Arquivos texto:** configuração do servidor (com a senha do MySQL cifrada em AES), auditoria diária, preferências do cliente e relatórios `.txt`.
- **3.13 Criptografia:** RSA-2048 para trocar a chave e AES-128 com IV aleatório em cada mensagem, mais um CRC-8 para detectar dados corrompidos.
- **3.14 Sockets e threads:** `ServerSocket` na porta 5050, uma thread por cliente e eventos em tempo real (chat, avisos e agenda).
- **Extra:** 30 testes JUnit 5 (ChecksumTest, CryptoTest, CanalSeguroTest, RegrasTest e ClienteTest).

## Arquivos antigos que mudaram

- `pom.xml`: saiu o JavaFX e entraram os três módulos.
- `database/schema.sql`: as cinco tabelas do Projeto I continuam e entraram duas novas, `usuario` e `mensagem_chat`.
- `README.md`: reescrito para o Projeto II.
- `.gitignore`: passa a ignorar `config/`, `logs/`, `dist/config/`, `dist/logs/` e `frontend/node_modules/`, onde ficam a senha cifrada, as chaves RSA e os logs de cada máquina.
- A pasta `src/` e o `VetCore.jar` antigos (versão JavaFX) continuam na raiz, mas não entram no build novo. Dá para apagar depois, porque estão no histórico.

## Usuários de demonstração

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `Admin@2026` | Administrador |
| `kaua` | `Vet@2026` | Veterinário (Dr. Kauã Ortega) |
| `david` | `Vet@2026` | Veterinário (Dr. David Sanchez) |
| `mateus` | `Vet@2026` | Recepção (Mateus Ohira) |

## Documentação e apresentação

A documentação ABNT (Word e PDF, 34 páginas) e a apresentação (18 slides com notas do apresentador) foram feitas fora deste repositório. Os capítulos são:

1. Introdução
2. Requisitos
3. Arquitetura
4. Banco
5. Conteúdo do semestre
6. Interface
7. Processo de desenvolvimento
8. Testes
9. Conclusão

Para editar no Word: depois de mudar o texto, clique com o botão direito no sumário e nas listas de figuras e de quadros e escolha **Atualizar campo**, depois **Atualizar o índice inteiro**.

O slide 16 tem o roteiro da demonstração em 6 passos:

1. Subir o servidor.
2. Conectar dois clientes (mateus e kaua).
3. Errar a senha do david 5 vezes para mostrar o bloqueio.
4. O Mateus agenda e o aviso aparece na tela do Kauã.
5. Atendimento com receita.
6. Chat e troca de idioma.

## Falta fazer

- [ ] Ensaiar a apresentação (entrega em 01/12/2026, 07h40, pelo Canvas)
- [ ] Confirmar com o Calvetti se a interface web vale como GUI
- [ ] Revisar e ajustar a documentação e os slides
- [ ] Apagar o `src/` e o `VetCore.jar` antigos, se ninguém for mais usar

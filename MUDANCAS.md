# O que mudou do Projeto I para o Projeto II (e adequação 100% Java Swing)

O passo a passo para compilar e rodar está no [README.md](README.md), e o mapa de cada requisito está no [REQUISITOS.md](REQUISITOS.md).

## Resumo

O VetCore 2.0 é composto por **dois aplicativos 100% Java com interface gráfica Swing codificada à mão**:

- **Servidor (`VetCore-Servidor.jar`):** único aplicativo que acessa o MySQL via JDBC. Atende cada cliente em uma thread própria (`ServerSocket`), mantém auditoria em arquivo texto e oferece painel Swing (ou modo `--console` para VM/nuvem).
- **Cliente (`VetCore-Cliente.jar`):** aplicativo desktop 100% Java Swing (`TelaPrincipalCliente` + 8 módulos + diálogos modais) conectado ao servidor por socket TCP cifrado (RSA-2048 + AES-128-CBC + CRC-8).

```mermaid
graph LR
    C["Cliente Java Swing<br/>(8 módulos + ImageIcon)"] -- "Socket TCP: RSA-2048, AES-128, CRC-8" --> S["Servidor Java + Swing"]
    S -- "JDBC" --> B[("MySQL vetcore_db")]
```

## Adequações realizadas para eliminar riscos na avaliação

1. **Cliente 100% Java Swing (Requisitos 3.1, 3.7 e 3.8):** substituída a interface React/PonteHttp por interface desktop completa escrita à mão em Java Swing, com paridade total dos 8 módulos (`PainelInicio`, `PainelAgenda`, `DialogoNovaConsulta`, `DialogoAtendimento`, `PainelPacientes`, `PainelTutores`, `PainelVeterinarios`, `PainelChat`, `PainelUsuarios`, `PainelConfiguracoes`), controle de perfis, tema Claro/Escuro, 5 idiomas ao vivo e notificações em tempo real.
2. **Repositório 100% Java puro:** removidos `frontend/`, `PonteHttp`, `Navegador`, `Json`, `resources/web/`, além do código legado JavaFX (`src/` e `VetCore.jar` do Projeto I). `compilar.bat` agora depende apenas de JDK 17 + Maven.
3. **Ícones `ImageIcon` em PNG (TP14):** criados 25 ícones PNG em `vetcore-comum/src/main/resources/icones/` carregados via `Icones.carregar(...)` tanto no Cliente quanto no Servidor (`TelaServidor` e `DialogoBanco`).
4. **Internacionalização completa (Requisito 3.11):** os 4 relatórios `.txt` (`Relatorios.java`) passaram a ser gerados nos 5 idiomas (`relatorios_*.properties`) acompanhando o idioma ativo no cliente, e as datas exibidas na `TelaServidor` e no cliente agora respeitam o `Locale` (`Datas.porExtenso` e `DateFormat`).
5. **Qualidade de código:** corrigidos avisos de `ActionEvent.CTRL_MASK` → `InputEvent.CTRL_DOWN_MASK` e `try-with-resources` do `Scanner` em `InicializadorBD`.

## Checklist final

- [x] Cliente 100% Java Swing codificado à mão (eliminado risco dos itens 3.1, 3.7 e 3.8)
- [x] Apagar `src/`, `VetCore.jar` antigos e arquivos React/Node
- [x] Ícones `ImageIcon`, relatórios `.txt` em 5 idiomas e datas localizadas
- [x] Atualizar as capturas de tela e o texto da documentação ABNT / slides (arquivos externos ao repositório)
- [ ] Ensaiar a apresentação (entrega em 01/12/2026, 07h40, pelo Canvas)

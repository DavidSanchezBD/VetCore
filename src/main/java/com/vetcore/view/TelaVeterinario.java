package com.vetcore.view;

import com.vetcore.dao.VeterinarioDAO;
import com.vetcore.model.Veterinario;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class TelaVeterinario {

    private VBox conteudoDinamico;
    private final VeterinarioDAO dao = new VeterinarioDAO();

    public VBox getLayout() {
        VBox layoutPrincipal = new VBox(20);
        layoutPrincipal.setPadding(new Insets(20));

        Label lblTitulo = new Label("Gerenciamento de Corpo Clínico (Veterinários)");
        lblTitulo.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");

        HBox barraOperacoes = new HBox(10);
        barraOperacoes.setAlignment(Pos.CENTER_LEFT);

        Button btnCadastrar = criarBotaoSubMenu("Cadastrar Médico");
        Button btnConsultar = criarBotaoSubMenu("Consultar CRMV");
        Button btnAlterar = criarBotaoSubMenu("Alterar Dados");
        Button btnExcluir = criarBotaoSubMenu("Excluir Profissional");

        barraOperacoes.getChildren().addAll(btnCadastrar, btnConsultar, btnAlterar, btnExcluir);

        conteudoDinamico = new VBox(15);
        conteudoDinamico.setPadding(new Insets(10));

        carregarTelaCadastro(); // Abre por padrão na tela de cadastro

        btnCadastrar.setOnAction(e -> carregarTelaCadastro());
        btnConsultar.setOnAction(e -> carregarTelaConsulta());
        btnAlterar.setOnAction(e -> carregarTelaAlteracao());
        btnExcluir.setOnAction(e -> carregarTelaExclusao());

        layoutPrincipal.getChildren().addAll(lblTitulo, barraOperacoes, conteudoDinamico);
        return layoutPrincipal;
    }

    // --- 1. CADASTRAR ---
    private void carregarTelaCadastro() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Novo Registro Profissional");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtNome = new TextField();
        txtNome.setPromptText("Nome completo do Veterinário");
        TextField txtCrmv = new TextField();
        txtCrmv.setPromptText("CRMV (Ex: CRMV-SP 12345)");
        TextField txtEspec = new TextField();
        txtEspec.setPromptText("Especialidade Médica");

        Label lblFeedback = new Label();
        Button btnSalvar = criarBotaoAcao("Salvar Veterinário", "#27AE60", "#2ECC71");

        btnSalvar.setOnAction(evento -> {
            if (txtNome.getText().isEmpty() || txtCrmv.getText().isEmpty()) {
                lblFeedback.setText("Nome e CRMV são obrigatórios!");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
                return;
            }

            Veterinario v = new Veterinario(txtNome.getText(), txtCrmv.getText(), txtEspec.getText());
            if (dao.inserir(v)) {
                lblFeedback.setText("Veterinário cadastrado com sucesso! ID: " + v.getId());
                lblFeedback.setStyle("-fx-text-fill: #27AE60; -fx-font-weight: bold;");
                txtNome.clear();
                txtCrmv.clear();
                txtEspec.clear();
            } else {
                lblFeedback.setText("Erro ao salvar. CRMV já cadastrado?");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtNome, txtCrmv, txtEspec, btnSalvar, lblFeedback);
    }

    // --- 2. CONSULTAR ---
    private void carregarTelaConsulta() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Buscar Ficha Técnica");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtBuscarCrmv = new TextField();
        txtBuscarCrmv.setPromptText("Digite o CRMV para pesquisa...");
        Button btnBuscar = criarBotaoAcao("Buscar Profissional", "#2980B9", "#3498DB");
        VBox painelResultado = new VBox(8);

        btnBuscar.setOnAction(e -> {
            painelResultado.getChildren().clear();
            Veterinario encontrado = dao.buscarPorCrmv(txtBuscarCrmv.getText().trim());
            if (encontrado != null) {
                Label lblNome = new Label("Médico: " + encontrado.getNome());
                Label lblCrmv = new Label("Registro: " + encontrado.getCrmv());
                Label lblEspec = new Label("Especialidade: " + encontrado.getEspecialidade());
                lblNome.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
                painelResultado.getChildren().addAll(new Label("ID no Banco: " + encontrado.getId()), lblNome, lblCrmv,
                        lblEspec);
            } else {
                Label lblErro = new Label("Veterinário não localizado no sistema.");
                lblErro.setStyle("-fx-text-fill: #C0392B;");
                painelResultado.getChildren().add(lblErro);
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarCrmv, btnBuscar, painelResultado);
    }

    // --- 3. ALTERAR ---
    private void carregarTelaAlteracao() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Modificar Ficha Cadastral");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtBuscarCrmv = new TextField();
        txtBuscarCrmv.setPromptText("Digite o CRMV para alteração...");
        Button btnCarregar = criarBotaoAcao("Carregar Dados", "#F39C12", "#F1C40F");
        VBox painelFormulario = new VBox(10);

        btnCarregar.setOnAction(e -> {
            painelFormulario.getChildren().clear();
            Veterinario encontrado = dao.buscarPorCrmv(txtBuscarCrmv.getText().trim());
            if (encontrado != null) {
                TextField txtNovoNome = new TextField(encontrado.getNome());
                TextField txtCrmvTrava = new TextField(encontrado.getCrmv());
                txtCrmvTrava.setEditable(false);
                txtCrmvTrava.setStyle("-fx-background-color: #ecf0f1; -fx-text-fill: #7f8c8d;");
                TextField txtNovaEspec = new TextField(encontrado.getEspecialidade());

                Button btnAtualizar = criarBotaoAcao("Confirmar Alterações", "#27AE60", "#2ECC71");
                Label lblMsg = new Label();

                btnAtualizar.setOnAction(evt -> {
                    encontrado.setNome(txtNovoNome.getText());
                    encontrado.setEspecialidade(txtNovaEspec.getText());
                    if (dao.alterar(encontrado)) {
                        lblMsg.setText("Cadastro atualizado com sucesso!");
                        lblMsg.setStyle("-fx-text-fill: #27AE60; -fx-font-weight: bold;");
                    }
                });

                painelFormulario.getChildren().addAll(
                        new Label("Nome Profissional:"), txtNovoNome,
                        new Label("CRMV (Bloqueado):"), txtCrmvTrava,
                        new Label("Especialidade:"), txtNovaEspec,
                        btnAtualizar, lblMsg);
            } else {
                painelFormulario.getChildren().add(new Label("Registro não encontrado para edição."));
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarCrmv, btnCarregar, painelFormulario);
    }

    // --- 4. EXCLUSAR ---
    private void carregarTelaExclusao() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Excluir Credencial do Sistema");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #C0392B;");

        TextField txtBuscarCrmv = new TextField();
        txtBuscarCrmv.setPromptText("Digite o CRMV do médico...");
        Button btnDeletar = criarBotaoAcao("Remover Sistema", "#C0392B", "#E74C3C");
        Label lblFeedback = new Label();

        btnDeletar.setOnAction(e -> {
            String crmv = txtBuscarCrmv.getText().trim();
            Veterinario encontrado = dao.buscarPorCrmv(crmv);
            if (encontrado != null) {
                if (dao.excluir(crmv)) {
                    lblFeedback.setText("Veterinário " + encontrado.getNome() + " excluído.");
                    lblFeedback.setStyle("-fx-text-fill: #27AE60;");
                    txtBuscarCrmv.clear();
                } else {
                    lblFeedback.setText("Erro: O profissional possui atendimentos/consultas registradas.");
                    lblFeedback.setStyle("-fx-text-fill: #C0392B;");
                }
            } else {
                lblFeedback.setText("CRMV não localizado.");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarCrmv, btnDeletar, lblFeedback);
    }

    private Button criarBotaoSubMenu(String texto) {
        Button btn = new Button(texto);
        String estiloNormal = "-fx-background-color: #E1E8ED; -fx-text-fill: #2C3E50; -fx-padding: 6px 12px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        String estiloHover = "-fx-background-color: #74B9FF; -fx-text-fill: white; -fx-padding: 6px 12px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        btn.setStyle(estiloNormal);
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseEntered(e -> btn.setStyle(estiloHover));
        btn.setOnMouseExited(e -> btn.setStyle(estiloNormal));
        return btn;
    }

    private Button criarBotaoAcao(String texto, String corHexBase, String corHexHover) {
        Button btn = new Button(texto);
        String base = "-fx-background-color: " + corHexBase
                + "; -fx-text-fill: white; -fx-padding: 8px 16px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        String hover = "-fx-background-color: " + corHexHover
                + "; -fx-text-fill: white; -fx-padding: 8px 16px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        btn.setStyle(base);
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(base));
        return btn;
    }
}
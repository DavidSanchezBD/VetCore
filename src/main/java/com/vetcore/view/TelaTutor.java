package com.vetcore.view;

import com.vetcore.dao.TutorDAO;
import com.vetcore.model.Tutor;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class TelaTutor {

    private VBox conteudoDinamico;
    private final TutorDAO dao = new TutorDAO();

    public VBox getLayout() {
        VBox layoutPrincipal = new VBox(20);
        layoutPrincipal.setPadding(new Insets(20));

        Label lblTitulo = new Label("Gerenciamento de Tutores");
        lblTitulo.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");

        HBox barraOperacoes = new HBox(10);
        barraOperacoes.setAlignment(Pos.CENTER_LEFT);

        Button btnCadastrar = criarBotaoSubMenu("Cadastrar");
        Button btnConsultar = criarBotaoSubMenu("Consultar");
        Button btnAlterar = criarBotaoSubMenu("Alterar");
        Button btnExcluir = criarBotaoSubMenu("Excluir");

        barraOperacoes.getChildren().addAll(btnCadastrar, btnConsultar, btnAlterar, btnExcluir);

        conteudoDinamico = new VBox(15);
        conteudoDinamico.setPadding(new Insets(10));
        
        carregarTelaCadastro();

        btnCadastrar.setOnAction(e -> carregarTelaCadastro());
        btnConsultar.setOnAction(e -> carregarTelaConsulta());
        btnAlterar.setOnAction(e -> carregarTelaAlteracao());
        btnExcluir.setOnAction(e -> carregarTelaExclusao());

        layoutPrincipal.getChildren().addAll(lblTitulo, barraOperacoes, conteudoDinamico);
        return layoutPrincipal;
    }

    // --- 1. CADASTRO ---
    private void carregarTelaCadastro() {
        conteudoDinamico.getChildren().clear();

        Label subTitulo = new Label("Novo Cadastro de Tutor");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtNome = new TextField(); txtNome.setPromptText("Nome completo");
        TextField txtCpf = new TextField(); txtCpf.setPromptText("CPF (apenas números)");
        TextField txtTelefone = new TextField(); txtTelefone.setPromptText("Telefone");
        TextField txtEmail = new TextField(); txtEmail.setPromptText("E-mail");
        
        Label lblFeedback = new Label();
        Button btnSalvar = criarBotaoAcao("Salvar no Banco", "#27AE60", "#2ECC71");

        btnSalvar.setOnAction(evento -> {
            if(txtNome.getText().isEmpty() || txtCpf.getText().isEmpty()) {
                lblFeedback.setText("Nome e CPF são obrigatórios!");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
                return;
            }
            
            Tutor novoTutor = new Tutor(txtNome.getText(), txtCpf.getText(), txtTelefone.getText(), txtEmail.getText());
            boolean sucesso = dao.inserir(novoTutor);
            
            if (sucesso) {
                lblFeedback.setText("Tutor cadastrado com sucesso!");
                lblFeedback.setStyle("-fx-text-fill: #27AE60; -fx-font-weight: bold;");
                txtNome.clear(); txtCpf.clear(); txtTelefone.clear(); txtEmail.clear();
            } else {
                lblFeedback.setText("Erro ao cadastrar tutor. CPF já existente?");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtNome, txtCpf, txtTelefone, txtEmail, btnSalvar, lblFeedback);
    }

    // --- 2. CONSULTA ---
    private void carregarTelaConsulta() {
        conteudoDinamico.getChildren().clear();

        Label subTitulo = new Label("Consultar Dados do Tutor por CPF");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtBuscarCpf = new TextField(); 
        txtBuscarCpf.setPromptText("Digite o CPF do tutor...");
        Button btnBuscar = criarBotaoAcao("Buscar Registro", "#2980B9", "#3498DB");

        VBox painelResultado = new VBox(8);

        btnBuscar.setOnAction(e -> {
            painelResultado.getChildren().clear();
            String cpfBusca = txtBuscarCpf.getText().trim();
            Tutor encontrado = dao.buscarPorCpf(cpfBusca); 
            
            if (encontrado != null) {
                Label lblNome = new Label("Nome: " + encontrado.getNome());
                Label lblCpf = new Label("CPF: " + encontrado.getCpf());
                Label lblTel = new Label("Telefone: " + encontrado.getTelefone());
                Label lblEmail = new Label("E-mail: " + encontrado.getEmail());
                
                lblNome.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
                painelResultado.getChildren().addAll(lblNome, lblCpf, lblTel, lblEmail);
            } else {
                Label lblErro = new Label("Nenhum tutor encontrado com o CPF informado.");
                lblErro.setStyle("-fx-text-fill: #C0392B;");
                painelResultado.getChildren().add(lblErro);
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarCpf, btnBuscar, painelResultado);
    }

    // --- 3. ALTERAÇÃO ---
    private void carregarTelaAlteracao() {
        conteudoDinamico.getChildren().clear();

        Label subTitulo = new Label("Alterar Dados do Tutor");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtBuscarCpf = new TextField(); 
        txtBuscarCpf.setPromptText("Digite o CPF do tutor que deseja alterar...");
        Button btnCarregar = criarBotaoAcao("Carregar Dados", "#F39C12", "#F1C40F");

        VBox painelFormulario = new VBox(10);

        btnCarregar.setOnAction(e -> {
            painelFormulario.getChildren().clear();
            String cpfBusca = txtBuscarCpf.getText().trim();
            Tutor encontrado = dao.buscarPorCpf(cpfBusca);

            if (encontrado != null) {
                TextField txtNovoNome = new TextField(encontrado.getNome());
                // CPF fica num campo desativado, pois é a chave, não deve ser alterado levianamente
                TextField txtCpfTrava = new TextField(encontrado.getCpf());
                txtCpfTrava.setEditable(false);
                txtCpfTrava.setStyle("-fx-background-color: #ecf0f1; -fx-text-fill: #7f8c8d;");
                
                TextField txtNovoTel = new TextField(encontrado.getTelefone());
                TextField txtNovoEmail = new TextField(encontrado.getEmail());
                
                Button btnAtualizar = criarBotaoAcao("Salvar Alterações", "#27AE60", "#2ECC71");
                Label lblMsg = new Label();

                btnAtualizar.setOnAction(evt -> {
                    encontrado.setNome(txtNovoNome.getText());
                    encontrado.setTelefone(txtNovoTel.getText());
                    encontrado.setEmail(txtNovoEmail.getText());
                    
                    boolean sucesso = dao.alterar(encontrado);
                    if (sucesso) {
                        lblMsg.setText("Dados atualizados com sucesso!");
                        lblMsg.setStyle("-fx-text-fill: #27AE60; -fx-font-weight: bold;");
                    } else {
                        lblMsg.setText("Erro ao atualizar os dados.");
                        lblMsg.setStyle("-fx-text-fill: #C0392B;");
                    }
                });

                painelFormulario.getChildren().addAll(
                    new Label("Nome:"), txtNovoNome, 
                    new Label("CPF (Bloqueado):"), txtCpfTrava,
                    new Label("Telefone:"), txtNovoTel, 
                    new Label("E-mail:"), txtNovoEmail, 
                    btnAtualizar, lblMsg
                );
            } else {
                Label lblErro = new Label("Tutor não encontrado para edição.");
                lblErro.setStyle("-fx-text-fill: #C0392B;");
                painelFormulario.getChildren().add(lblErro);
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarCpf, btnCarregar, painelFormulario);
    }

    // --- 4. EXCLUSÃO ---
    private void carregarTelaExclusao() {
        conteudoDinamico.getChildren().clear();

        Label subTitulo = new Label("Excluir Tutor do Sistema");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #C0392B;");

        TextField txtBuscarCpf = new TextField(); 
        txtBuscarCpf.setPromptText("Digite o CPF para exclusão definitiva...");
        Button btnDeletar = criarBotaoAcao("Excluir Registro", "#C0392B", "#E74C3C");
        Label lblFeedback = new Label();

        btnDeletar.setOnAction(e -> {
            String cpfBusca = txtBuscarCpf.getText().trim();
            Tutor encontrado = dao.buscarPorCpf(cpfBusca);
            
            if (encontrado != null) {
                boolean sucesso = dao.excluir(cpfBusca);
                if (sucesso) {
                    lblFeedback.setText("Registro de " + encontrado.getNome() + " removido!");
                    lblFeedback.setStyle("-fx-text-fill: #27AE60; -fx-font-weight: bold;");
                    txtBuscarCpf.clear();
                } else {
                    lblFeedback.setText("Erro: Este tutor possui animais ou consultas atreladas?");
                    lblFeedback.setStyle("-fx-text-fill: #C0392B;");
                }
            } else {
                lblFeedback.setText("Impossível excluir: CPF não encontrado.");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarCpf, btnDeletar, lblFeedback);
    }

    // --- COMPONENTES DINÂMICOS / AUXILIARES ---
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
        String base = "-fx-background-color: " + corHexBase + "; -fx-text-fill: white; -fx-padding: 8px 16px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        String hover = "-fx-background-color: " + corHexHover + "; -fx-text-fill: white; -fx-padding: 8px 16px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        
        btn.setStyle(base);
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(base));
        return btn;
    }
}
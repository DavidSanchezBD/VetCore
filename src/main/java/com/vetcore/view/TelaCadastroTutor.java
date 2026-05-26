package com.vetcore.view;

import com.vetcore.dao.TutorDAO;
import com.vetcore.model.Tutor;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class TelaCadastroTutor {

    private final TutorDAO dao = new TutorDAO();
    private final ObservableList<Tutor> dadosTabela = FXCollections.observableArrayList();

    private TextField txtNome;
    private TextField txtCpf;
    private TextField txtTelefone;
    private TextField txtEmail;
    private TableView<Tutor> tabela;

    // Guarda o tutor selecionado na tabela (null = novo cadastro)
    private Tutor tutorSelecionado = null;

    public void exibir(Stage palco) {
        Label lblTitulo = new Label("Cadastro de Tutores");
        lblTitulo.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        // Formulario
        txtNome = new TextField();
        txtNome.setPromptText("Nome completo");

        txtCpf = new TextField();
        txtCpf.setPromptText("CPF");

        txtTelefone = new TextField();
        txtTelefone.setPromptText("Telefone");

        txtEmail = new TextField();
        txtEmail.setPromptText("E-mail");

        GridPane formulario = new GridPane();
        formulario.setHgap(10);
        formulario.setVgap(8);
        formulario.add(new Label("Nome:"), 0, 0);
        formulario.add(txtNome, 1, 0);
        formulario.add(new Label("CPF:"), 0, 1);
        formulario.add(txtCpf, 1, 1);
        formulario.add(new Label("Telefone:"), 0, 2);
        formulario.add(txtTelefone, 1, 2);
        formulario.add(new Label("E-mail:"), 0, 3);
        formulario.add(txtEmail, 1, 3);
        GridPane.setHgrow(txtNome, Priority.ALWAYS);
        GridPane.setHgrow(txtCpf, Priority.ALWAYS);
        GridPane.setHgrow(txtTelefone, Priority.ALWAYS);
        GridPane.setHgrow(txtEmail, Priority.ALWAYS);

        // Botoes
        Button btnNovo = new Button("Novo");
        Button btnSalvar = new Button("Salvar");
        Button btnAlterar = new Button("Alterar");
        Button btnExcluir = new Button("Excluir");

        btnNovo.setOnAction(e -> limparFormulario());
        btnSalvar.setOnAction(e -> salvar());
        btnAlterar.setOnAction(e -> alterar());
        btnExcluir.setOnAction(e -> excluir());

        HBox botoes = new HBox(8, btnNovo, btnSalvar, btnAlterar, btnExcluir);
        botoes.setAlignment(Pos.CENTER_LEFT);

        // Tabela
        tabela = new TableView<>(dadosTabela);
        TableColumn<Tutor, Number> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(
                c.getValue().getId() == null ? 0 : c.getValue().getId()));
        colId.setPrefWidth(50);

        TableColumn<Tutor, String> colNome = new TableColumn<>("Nome");
        colNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colNome.setPrefWidth(200);

        TableColumn<Tutor, String> colCpf = new TableColumn<>("CPF");
        colCpf.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCpf()));
        colCpf.setPrefWidth(130);

        TableColumn<Tutor, String> colTel = new TableColumn<>("Telefone");
        colTel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelefone()));
        colTel.setPrefWidth(130);

        TableColumn<Tutor, String> colEmail = new TableColumn<>("E-mail");
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colEmail.setPrefWidth(200);

        tabela.getColumns().add(colId);
        tabela.getColumns().add(colNome);
        tabela.getColumns().add(colCpf);
        tabela.getColumns().add(colTel);
        tabela.getColumns().add(colEmail);

        // Ao clicar numa linha, preenche o formulario
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> {
            if (novo != null) {
                tutorSelecionado = novo;
                txtNome.setText(novo.getNome());
                txtCpf.setText(novo.getCpf());
                txtTelefone.setText(novo.getTelefone());
                txtEmail.setText(novo.getEmail());
            }
        });

        VBox.setVgrow(tabela, Priority.ALWAYS);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(lblTitulo, formulario, botoes, new Label("Tutores cadastrados:"), tabela);

        Scene cena = new Scene(layout, 760, 560);
        palco.setTitle("VetCore - Tutores");
        palco.setScene(cena);
        palco.show();

        atualizarTabela();
    }

    private void salvar() {
        if (txtNome.getText().isBlank() || txtCpf.getText().isBlank()) {
            alerta(AlertType.WARNING, "Nome e CPF sao obrigatorios.");
            return;
        }
        Tutor t = new Tutor(
                txtNome.getText().trim(),
                txtCpf.getText().trim(),
                txtTelefone.getText().trim(),
                txtEmail.getText().trim());

        if (dao.inserir(t)) {
            alerta(AlertType.INFORMATION, "Tutor salvo com sucesso.");
            limparFormulario();
            atualizarTabela();
        } else {
            alerta(AlertType.ERROR, "Erro ao salvar tutor (verifique CPF duplicado).");
        }
    }

    private void alterar() {
        if (tutorSelecionado == null) {
            alerta(AlertType.WARNING, "Selecione um tutor na tabela para alterar.");
            return;
        }
        tutorSelecionado.setNome(txtNome.getText().trim());
        tutorSelecionado.setCpf(txtCpf.getText().trim());
        tutorSelecionado.setTelefone(txtTelefone.getText().trim());
        tutorSelecionado.setEmail(txtEmail.getText().trim());

        if (dao.alterar(tutorSelecionado)) {
            alerta(AlertType.INFORMATION, "Tutor alterado com sucesso.");
            limparFormulario();
            atualizarTabela();
        } else {
            alerta(AlertType.ERROR, "Erro ao alterar tutor.");
        }
    }

    private void excluir() {
        if (tutorSelecionado == null) {
            alerta(AlertType.WARNING, "Selecione um tutor na tabela para excluir.");
            return;
        }
        Alert confirm = new Alert(AlertType.CONFIRMATION,
                "Excluir o tutor \"" + tutorSelecionado.getNome() + "\"?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(resposta -> {
            if (resposta == ButtonType.YES) {
                if (dao.excluir(tutorSelecionado.getId())) {
                    alerta(AlertType.INFORMATION, "Tutor excluido.");
                    limparFormulario();
                    atualizarTabela();
                } else {
                    alerta(AlertType.ERROR, "Erro ao excluir (pode ter animais vinculados).");
                }
            }
        });
    }

    private void limparFormulario() {
        tutorSelecionado = null;
        txtNome.clear();
        txtCpf.clear();
        txtTelefone.clear();
        txtEmail.clear();
        tabela.getSelectionModel().clearSelection();
    }

    private void atualizarTabela() {
        dadosTabela.setAll(dao.listar());
    }

    private void alerta(AlertType tipo, String msg) {
        Alert a = new Alert(tipo, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }
}

package com.vetcore.view;

import com.vetcore.dao.TutorDAO;
import com.vetcore.model.Tutor;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class TelaCadastroTutor {

    public void exibir(Stage palco) {
        // 1. Criação dos Componentes Visuais
        Label lblTitulo = new Label("Cadastro de Tutor");
        lblTitulo.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField txtNome = new TextField();
        txtNome.setPromptText("Nome completo");

        TextField txtCpf = new TextField();
        txtCpf.setPromptText("CPF (apenas números)");

        TextField txtTelefone = new TextField();
        txtTelefone.setPromptText("Telefone");

        TextField txtEmail = new TextField();
        txtEmail.setPromptText("E-mail");

        Button btnSalvar = new Button("Salvar no Banco");

        // 2. Ação do Botão (O nosso Controller embutido)
        btnSalvar.setOnAction(evento -> {
            // Pegamos o texto digitado na tela e criamos o Model
            Tutor novoTutor = new Tutor(
                txtNome.getText(), 
                txtCpf.getText(), 
                txtTelefone.getText(), 
                txtEmail.getText()
            );

            // Chamamos o DAO para gravar no MySQL
            TutorDAO dao = new TutorDAO();
            dao.inserir(novoTutor);

            // Limpa os campos após salvar
            txtNome.clear();
            txtCpf.clear();
            txtTelefone.clear();
            txtEmail.clear();
            
            System.out.println("Tutor capturado pela interface e enviado ao DAO!");
        });

        // 3. Organização do Layout (Empilhando os itens verticalmente)
        VBox layout = new VBox(10); // 10 pixels de espaçamento
        layout.setPadding(new Insets(20)); // Margem das bordas
        layout.getChildren().addAll(lblTitulo, txtNome, txtCpf, txtTelefone, txtEmail, btnSalvar);

        // 4. Configuração da Cena e Exibição
        Scene cena = new Scene(layout, 400, 350);
        palco.setTitle("VetCore - Novo Tutor");
        palco.setScene(cena);
        palco.show();
    }
}
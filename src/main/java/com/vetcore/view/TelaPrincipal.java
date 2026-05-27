package com.vetcore.view;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.Cursor;

public class TelaPrincipal {

    // O painel principal que vai segurar toda a estrutura
    private BorderPane layoutPrincipal;

    public void exibir(Stage palco) {
        layoutPrincipal = new BorderPane();

        // 1. Criando o Menu Lateral (Esquerda)
        VBox menuLateral = new VBox(15);
        menuLateral.setPadding(new Insets(20));
        menuLateral.setStyle("-fx-background-color: #2C3E50;"); // Cor escura para o menu
        menuLateral.setPrefWidth(200);

        Button btnDashboard = criarBotaoMenu("Dashboard");
        Button btnTutores = criarBotaoMenu("Tutores");
        Button btnAnimais = criarBotaoMenu("Pacientes");
        Button btnVeterinarios = criarBotaoMenu("Veterinários");

        menuLateral.getChildren().addAll(btnDashboard, btnTutores, btnAnimais, btnVeterinarios);
        
        // Fixando o menu na esquerda do BorderPane
        layoutPrincipal.setLeft(menuLateral);

        // 2. Criando a Área Central Padrão (Dashboard Vazio)
        Label mensagemBemVindo = new Label("Bem-vindo ao VetCore.\nSelecione um módulo ao lado.");
        mensagemBemVindo.setStyle("-fx-font-size: 18px;");
        layoutPrincipal.setCenter(mensagemBemVindo);

        // 3. Ações de Navegação do Menu Lateral

        // Ação do botão Dashboard: Devolve a mensagem de boas-vindas original ao centro
        btnDashboard.setOnAction(evento -> {
            layoutPrincipal.setCenter(mensagemBemVindo);
        });

        // Ação do botão Tutores: Instancia e injeta o módulo completo de gerenciamento
        btnTutores.setOnAction(evento -> {
            TelaTutor moduloTutor = new TelaTutor();
            layoutPrincipal.setCenter(moduloTutor.getLayout()); 
        });

        // Ação do botão Pacientes: Instancia e injeta o prontuário
        btnAnimais.setOnAction(evento -> {
            TelaPaciente telaPaciente = new TelaPaciente();
            layoutPrincipal.setCenter(telaPaciente.getLayout()); 
        });

        btnVeterinarios.setOnAction(evento -> {
            TelaVeterinario telaVet = new TelaVeterinario();
            layoutPrincipal.setCenter(telaVet.getLayout());
        });

        // 4. Exibindo a Janela Mestre
        Scene cena = new Scene(layoutPrincipal, 900, 600);
        palco.setTitle("VetCore - Sistema de Gestão Veterinária");
        palco.setScene(cena);
        palco.show();
    }

// Método auxiliar atualizado para UX dinâmico e botões animados
    private Button criarBotaoMenu(String texto) {
        Button btn = new Button(texto);
        btn.setMaxWidth(Double.MAX_VALUE); 
        
        // Estilos CSS definidos em variáveis para facilitar a troca
        String estiloBase = "-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: bold; -fx-padding: 10px;";
        String estiloHover = "-fx-background-color: #34495E; -fx-text-fill: #48DBFB; -fx-font-size: 15px; -fx-font-weight: bold; -fx-padding: 10px; -fx-background-radius: 5px;";
        
        btn.setStyle(estiloBase);

        // 1. Feedback visual: Muda o cursor para a "mãozinha"
        btn.setCursor(Cursor.HAND);

        // 2. Efeito Hover: Muda o fundo e a cor do texto ao passar o mouse
        btn.setOnMouseEntered(e -> btn.setStyle(estiloHover));
        btn.setOnMouseExited(e -> btn.setStyle(estiloBase));

        // 3. Animação Mecânica de Clique: Dá aquele efeito de botão "afundando" rápido e responsivo
        btn.setOnMousePressed(e -> {
            btn.setScaleX(0.95);
            btn.setScaleY(0.95);
        });
        
        // Quando o usuário solta o clique, o botão volta ao tamanho original (100%)
        btn.setOnMouseReleased(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        });

        return btn;
    }
}
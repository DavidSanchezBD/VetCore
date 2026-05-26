package com.vetcore;

import com.vetcore.view.TelaCadastroTutor;

import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage palcoPrincipal) {
        // Instancia a nossa View e chama o método exibir, passando o palco
        TelaCadastroTutor telaTutor = new TelaCadastroTutor();
        telaTutor.exibir(palcoPrincipal);
    }

    public static void main(String[] args) {
        // Inicializa o JavaFX
        launch(args);
    }
}
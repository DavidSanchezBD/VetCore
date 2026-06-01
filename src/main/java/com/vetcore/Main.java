package com.vetcore;

import com.vetcore.view.TelaPrincipal;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage palcoPrincipal) {
        // Instancia a TelaPrincipal que funciona como o contentor mestre
        TelaPrincipal telaPrincipal = new TelaPrincipal();
        telaPrincipal.exibir(palcoPrincipal);
    }

    public static void main(String[] args) {
        // Executa a aplicação JavaFX
        launch(args);
    }
}

package com.vetcore;

public class AppLauncher {
    public static void main(String[] args) {
        // Esta classe serve apenas para driblar o erro de runtime do JavaFX
        // e chamar a classe Main verdadeira.
        Main.main(args);
    }
}
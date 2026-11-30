package com.vetcore.cliente.ui;

/** Contrato comum aos paineis de modulo do Cliente Swing. */
public interface PainelModulo
{   void recarregar();
    void aplicaIdioma();
    default void aplicaTema() { }
}

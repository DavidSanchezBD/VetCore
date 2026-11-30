package com.vetcore.comum.ui;

import static org.junit.jupiter.api.Assertions.*;

import javax.swing.ImageIcon;
import org.junit.jupiter.api.Test;

/** Garante que todos os recursos de icone PNG da aula 14 existem e carregam corretamente. */
class IconesTest
{
    @Test
    void todosOsIconesCarregamComDimensoesValidas()
    {   for (String nome : Icones.TODOS)
        {   ImageIcon ic = Icones.carregar(nome);
            assertNotNull(ic, "Icone nulo: " + nome);
            assertTrue(ic.getIconWidth() > 0, "Largura invalida em " + nome);
            assertTrue(ic.getIconHeight() > 0, "Altura invalida em " + nome);
        }
    }
}

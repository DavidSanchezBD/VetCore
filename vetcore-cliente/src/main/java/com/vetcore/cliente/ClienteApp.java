package com.vetcore.cliente;

import com.vetcore.cliente.rede.ConexaoServidor;
import com.vetcore.cliente.ui.TelaPrincipalCliente;
import com.vetcore.cliente.ui.Tema;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ponto de entrada do CLIENTE VetCore 2.0 (100% Java Swing, codificado a mao).
 *
 *   java -jar VetCore-Cliente.jar
 *   java -jar VetCore-Cliente.jar --servidor=10.0.0.5:5050 --conectar
 */
public class ClienteApp
{
    public static void main(String[] args)
    {   Preferencias prefs = new Preferencias();
        boolean conectarJa = false;
        for (String a : args)
        {   if (a.equals("--conectar"))
                conectarJa = true;
            else if (a.startsWith("--servidor="))
            {   String[] hp = a.substring(11).split(":");
                prefs.set("servidor.host", hp[0]);
                if (hp.length > 1)
                    prefs.set("servidor.porta", hp[1]);
            }
        }
        IdiomaCliente.setIdioma(IdiomaCliente.paraLocale(prefs.get("idioma")));
        Tema.setEscuro(!"claro".equalsIgnoreCase(prefs.get("tema")));

        ConexaoServidor conexao = new ConexaoServidor();
        final boolean autoConectar = conectarJa;
        SwingUtilities.invokeLater(() ->
        {   try
            {   UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            }
            catch (Exception e)
            {   // segue com o padrao
            }
            TelaPrincipalCliente tela = new TelaPrincipalCliente(conexao, prefs);
            tela.setVisible(true);
            if (autoConectar)
                tela.conectarAutomatico();
        });
    }
}

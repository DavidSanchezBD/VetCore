package com.vetcore.cliente;

import com.vetcore.cliente.rede.ConexaoServidor;
import com.vetcore.cliente.web.PonteHttp;
import java.io.IOException;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ponto de entrada do CLIENTE VetCore.
 *
 *   java -jar VetCore-Cliente.jar                       -> janela Swing + interface
 *   java -jar VetCore-Cliente.jar --servidor=10.0.0.5:5050 --conectar
 *   java -jar VetCore-Cliente.jar --sem-janela          -> so a ponte (testes)
 *   opcoes: --porta-web=8090
 */
public class ClienteApp
{
    public static void main(String[] args) throws IOException
    {   Preferencias prefs = new Preferencias();
        boolean semJanela = false, conectarJa = false;
        int portaWeb = 8090;
        for (String a : args)
        {   if (a.equals("--sem-janela"))           semJanela = true;
            else if (a.equals("--conectar"))        conectarJa = true;
            else if (a.startsWith("--porta-web="))  portaWeb = Integer.parseInt(a.substring(12));
            else if (a.startsWith("--servidor="))
            {   String[] hp = a.substring(11).split(":");
                prefs.set("servidor.host", hp[0]);
                if (hp.length > 1)
                    prefs.set("servidor.porta", hp[1]);
            }
        }
        IdiomaCliente.setIdioma(IdiomaCliente.paraLocale(prefs.get("idioma")));

        ConexaoServidor conexao = new ConexaoServidor();
        PonteHttp ponte = new PonteHttp(conexao, prefs);
        ponte.iniciar(portaWeb);
        System.out.println("Interface do VetCore em " + ponte.getUrl());

        if (semJanela)
        {   if (conectarJa)
            {   try
                {   conexao.conectar(prefs.get("servidor.host"), prefs.getPorta());
                    System.out.println("Conectado a " + conexao.getHost() + ":" + conexao.getPorta()
                                     + " | chave do servidor " + conexao.getImpressaoDigital());
                }
                catch (IOException e)
                {   System.out.println("Falha ao conectar: " + e.getMessage());
                }
            }
            return;                                 // a ponte HTTP segue rodando
        }

        final boolean conectar = conectarJa;
        SwingUtilities.invokeLater(() ->
        {   try
            {   UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            }
            catch (Exception e)
            {   // visual padrao
            }
            TelaCliente tela = new TelaCliente(conexao, ponte, prefs);
            tela.setVisible(true);
            if (conectar)
                tela.conectar(true);
        });
    }
}

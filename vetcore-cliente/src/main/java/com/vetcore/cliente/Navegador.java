package com.vetcore.cliente;

import java.awt.Desktop;
import java.io.File;
import java.net.URI;

/**
 * Abre a interface. Prefere o Edge ou o Chrome em "modo aplicativo" (--app), que abre
 * uma janela propria, sem barra de endereco: parece um programa de desktop.
 * Se nao achar nenhum dos dois, usa o navegador padrao do sistema.
 */
public final class Navegador
{   private Navegador() { }

    public static void abrir(String url)
    {   String[] candidatos =
        {   System.getenv("ProgramFiles(x86)") + "\\Microsoft\\Edge\\Application\\msedge.exe",
            System.getenv("ProgramFiles") + "\\Microsoft\\Edge\\Application\\msedge.exe",
            System.getenv("ProgramFiles") + "\\Google\\Chrome\\Application\\chrome.exe",
            System.getenv("LOCALAPPDATA") + "\\Google\\Chrome\\Application\\chrome.exe",
            "/usr/bin/google-chrome", "/usr/bin/chromium", "/usr/bin/microsoft-edge",
            "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
        };
        for (String c : candidatos)
        {   if (c != null && !c.startsWith("null") && new File(c).isFile())
            {   try
                {   new ProcessBuilder(c, "--app=" + url, "--window-size=1440,900").start();
                    return;
                }
                catch (Exception e)
                {   // tenta o proximo
                }
            }
        }
        try
        {   Desktop.getDesktop().browse(new URI(url));
        }
        catch (Exception e)
        {   System.out.println("Abra no navegador: " + url);
        }
    }
}

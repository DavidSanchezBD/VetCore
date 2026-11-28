package com.vetcore.cliente;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Formatter;
import java.util.List;

/**
 * Grava relatorios recebidos do servidor como ARQUIVOS TEXTO na maquina do usuario
 * (pasta Documentos/VetCore), usando Formatter como na aula 16.
 */
public final class Exportador
{   private Exportador() { }

    public static File pasta()
    {   File docs = new File(System.getProperty("user.home"), "Documents");
        if (!docs.isDirectory())
            docs = new File(System.getProperty("user.home"), "Documentos");
        if (!docs.isDirectory())
            docs = new File(System.getProperty("user.home"));
        return new File(docs, "VetCore");
    }

    public static File gravar(String nomeArquivo, List<?> linhas) throws IOException
    {   // o nome vem do servidor: nunca deixa sair da pasta (nada de "..\")
        String seguro = nomeArquivo.replaceAll("[^A-Za-z0-9._-]", "_");
        if (seguro.startsWith("."))
            seguro = "_" + seguro;
        File dir = pasta();
        dir.mkdirs();
        File f = new File(dir, seguro);
        try (Formatter out = new Formatter(f, StandardCharsets.UTF_8.name()))
        {   for (Object l : linhas)
                out.format("%s%n", l);
        }
        return f;
    }

    public static void abrirPasta()
    {   try
        {   File p = pasta();
            p.mkdirs();
            if (Desktop.isDesktopSupported())
                Desktop.getDesktop().open(p);
        }
        catch (IOException | UnsupportedOperationException e)
        {   System.err.println("Nao foi possivel abrir a pasta: " + e.getMessage());
        }
    }
}

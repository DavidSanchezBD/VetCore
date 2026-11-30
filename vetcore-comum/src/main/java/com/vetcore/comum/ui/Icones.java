package com.vetcore.comum.ui;

import java.awt.Image;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.ImageIcon;

/**
 * Carregador centralizado de icones PNG com {@link ImageIcon} (aula 14).
 * Todos os arquivos ficam em /icones/*.png no modulo vetcore-comum e sao
 * compartilhados pela janela Swing do servidor e pela interface Swing do cliente.
 */
public final class Icones
{   private static final Map<String, ImageIcon> CACHE = new ConcurrentHashMap<>();

    public static final String[] TODOS =
    {   "app", "app-20", "painel", "agenda", "pacientes", "tutores", "veterinarios",
        "chat", "usuarios", "config", "servidor", "banco", "auditoria", "seguranca",
        "adicionar", "editar", "excluir", "buscar", "exportar", "iniciar", "parar",
        "aviso", "sair", "idioma", "tema"
    };

    private Icones() { }

    /** Carrega (com cache) um ImageIcon de /icones/<nome>.png. */
    public static ImageIcon carregar(String nome)
    {   return CACHE.computeIfAbsent(nome, k ->
        {   URL url = Icones.class.getResource("/icones/" + k + ".png");
            if (url == null)
                throw new IllegalArgumentException("Icone nao encontrado: /icones/" + k + ".png");
            return new ImageIcon(url);
        });
    }

    /** Devolve a {@link Image} pronta para JFrame.setIconImage(...). */
    public static Image imagem(String nome)
    {   return carregar(nome).getImage();
    }
}

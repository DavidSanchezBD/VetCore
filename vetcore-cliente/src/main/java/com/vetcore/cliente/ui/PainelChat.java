package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * Chat da equipe em tempo real (aula 23 — Java Sockets bidirecional + Threads).
 * Carrega o historico salvo no MySQL e recebe novas mensagens instantaneamente
 * via evento EV_CHAT empurrado pelo servidor.
 */
public class PainelChat extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JLabel subtituloLabel = new JLabel();
    private final JLabel dicaLabel = new JLabel();
    private final JTextArea historicoArea = new JTextArea();
    private final JTextField mensagemField = new JTextField();
    private final JButton enviarBtn = Tema.botaoPrimario("");

    private final JLabel onlineTit = new JLabel();
    private final DefaultListModel<String> modeloOnline = new DefaultListModel<>();
    private final JList<String> listaOnline = new JList<>(modeloOnline);

    public PainelChat(TelaPrincipalCliente app)
    {   this.app = app;
        setLayout(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Area principal do chat
        JPanel principal = Tema.cartao(null);
        principal.setLayout(new BorderLayout(0, 10));

        subtituloLabel.setIcon(Icones.carregar("chat"));
        subtituloLabel.putClientProperty("vetcore.tom", "suave");

        historicoArea.setEditable(false);
        historicoArea.setLineWrap(true);
        historicoArea.setWrapStyleWord(true);
        historicoArea.setFont(Tema.fonte(Font.PLAIN, 13.5f));

        JPanel envio = new JPanel(new BorderLayout(8, 4));
        envio.setOpaque(false);
        enviarBtn.setIcon(Icones.carregar("iniciar"));
        enviarBtn.addActionListener(e -> enviar());
        mensagemField.addActionListener(e -> enviar());
        dicaLabel.putClientProperty("vetcore.tom", "suave");
        dicaLabel.setFont(Tema.fonte(Font.PLAIN, 11.5f));
        envio.add(mensagemField, BorderLayout.CENTER);
        envio.add(enviarBtn, BorderLayout.EAST);
        envio.add(dicaLabel, BorderLayout.SOUTH);

        principal.add(subtituloLabel, BorderLayout.NORTH);
        principal.add(new JScrollPane(historicoArea), BorderLayout.CENTER);
        principal.add(envio, BorderLayout.SOUTH);

        // Barra lateral de usuarios online
        JPanel lateral = Tema.cartao(null);
        lateral.setLayout(new BorderLayout(0, 8));
        lateral.setPreferredSize(new Dimension(250, 0));
        onlineTit.setFont(Tema.fonte(Font.BOLD, 13.5f));
        onlineTit.setIcon(Icones.carregar("tutores"));
        lateral.add(onlineTit, BorderLayout.NORTH);
        lateral.add(new JScrollPane(listaOnline), BorderLayout.CENTER);

        add(principal, BorderLayout.CENTER);
        add(lateral, BorderLayout.EAST);
        aplicaIdioma();
    }

    @Override
    public void recarregar()
    {   app.executar("chat.historico", Map.of(), r ->
        {   if (!r.isOk())
                return;
            historicoArea.setText("");
            for (Map<String, Object> m : DadosMapa.listaMapas(r.getDados()))
                anexar(m);
            mensagemField.requestFocusInWindow();
        });
        atualizaOnline(app.getOnline());
    }

    public void receberMensagem(Map<String, Object> m)
    {   anexar(m);
    }

    private void anexar(Map<String, Object> m)
    {   String data = IdiomaCliente.dataHora(DadosMapa.str(m, "enviadaEm"));
        String nome = DadosMapa.str(m, "nome");
        String perfil = DadosMapa.str(m, "perfil");
        String texto = DadosMapa.str(m, "texto");
        String tagPerfil = perfil.isEmpty() ? "" : " [" + IdiomaCliente.get("perfil." + perfil) + "]";
        historicoArea.append("[" + data + "] " + nome + tagPerfil + ":\n  " + texto + "\n\n");
        historicoArea.setCaretPosition(historicoArea.getDocument().getLength());
    }

    private void enviar()
    {   String texto = mensagemField.getText().trim();
        if (texto.isEmpty())
            return;
        mensagemField.setEnabled(false);
        enviarBtn.setEnabled(false);
        app.executar("chat.enviar", DadosMapa.params("texto", texto), r ->
        {   mensagemField.setEnabled(true);
            enviarBtn.setEnabled(true);
            if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   mensagemField.setText("");
                anexar(DadosMapa.mapa(r.getDados()));
                mensagemField.requestFocusInWindow();
            }
        });
    }

    public void atualizaOnline(List<Map<String, Object>> lista)
    {   modeloOnline.clear();
        for (Map<String, Object> u : lista)
            modeloOnline.addElement("● " + DadosMapa.str(u, "nome") + " (" + IdiomaCliente.get("perfil." + DadosMapa.str(u, "perfil")) + ")");
    }

    @Override
    public void aplicaIdioma()
    {   subtituloLabel.setText(IdiomaCliente.get("equipe.subtitulo"));
        enviarBtn.setText(IdiomaCliente.get("equipe.enviar"));
        dicaLabel.setText(IdiomaCliente.get("equipe.dica"));
        onlineTit.setText(IdiomaCliente.get("painel.equipeOnline"));
        mensagemField.setToolTipText(IdiomaCliente.get("equipe.escreva"));
    }
}

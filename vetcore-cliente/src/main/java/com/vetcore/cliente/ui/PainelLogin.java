package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.Mensagem;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Tela inicial de Conexao + Login do Cliente Swing.
 * Reune conexao TCP cifrada (RSA-2048 + AES-128 + CRC-8), autenticacao com
 * JPasswordField (char[] zerado apos o envio), alerta de Caps Lock e seletor
 * de idioma/tema ao vivo.
 */
public class PainelLogin extends JPanel
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JLabel brandSubLabel = new JLabel();
    private final JLabel sloganLabel = new JLabel();
    private final JLabel descLabel = new JLabel();
    private final JLabel rec1Label = new JLabel();
    private final JLabel rec2Label = new JLabel();
    private final JLabel rec3Label = new JLabel();

    private final JLabel tituloLabel = new JLabel();
    private final JLabel subtituloLabel = new JLabel();
    private final JLabel hostLabel = new JLabel();
    private final JLabel portaLabel = new JLabel();
    private final JTextField hostField = new JTextField(14);
    private final JTextField portaField = new JTextField(5);
    private final JButton conectarButton = Tema.botaoSecundario("");
    private final JLabel statusConexaoLabel = new JLabel();
    private final JLabel chaveLabel = new JLabel();

    private final JLabel usuarioLabel = new JLabel();
    private final JLabel senhaLabel = new JLabel();
    private final JTextField usuarioField = new JTextField(20);
    private final JPasswordField senhaField = new JPasswordField(20);
    private final JCheckBox mostrarSenhaCheck = new JCheckBox();
    private final JLabel capsLabel = new JLabel(" ");
    private final JLabel erroLabel = new JLabel(" ");
    private final JButton entrarButton = Tema.botaoPrimario("");
    private final JLabel segurancaLabel = new JLabel();

    private final JLabel idiomaLabel = new JLabel();
    private final JComboBox<Locale> idiomaCombo = new JComboBox<>(IdiomaCliente.SUPORTADOS);
    private final JButton temaButton = Tema.botaoSecundario("");

    private final char echoPadrao;
    private boolean conectando;
    private boolean autenticando;

    public PainelLogin(TelaPrincipalCliente app)
    {   this.app = app;
        this.echoPadrao = senhaField.getEchoChar();
        setLayout(new GridLayout(1, 2));

        add(criaPainelEsquerdo());
        add(criaPainelDireito());

        hostField.setText(app.getPrefs().get("servidor.host"));
        portaField.setText(String.valueOf(app.getPrefs().getPorta()));
        idiomaCombo.setSelectedItem(IdiomaCliente.getIdioma());
        idiomaCombo.setRenderer(new DefaultListCellRenderer()
        {   private static final long serialVersionUID = 1L;
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object v, int i, boolean s, boolean f)
            {   super.getListCellRendererComponent(list, v, i, s, f);
                if (v instanceof Locale)
                    setText(IdiomaCliente.nomeNativo((Locale) v));
                return this;
            }
        });
        idiomaCombo.addActionListener(e ->
        {   Locale l = (Locale) idiomaCombo.getSelectedItem();
            if (l != null && !l.equals(IdiomaCliente.getIdioma()))
                app.trocarIdioma(l);
        });
        temaButton.setIcon(Icones.carregar("tema"));
        temaButton.addActionListener(e -> app.alternarTema());

        conectarButton.setIcon(Icones.carregar("servidor"));
        conectarButton.addActionListener(e -> conectar(false));
        entrarButton.setIcon(Icones.carregar("seguranca"));
        entrarButton.addActionListener(e -> entrar());

        mostrarSenhaCheck.addActionListener(e ->
            senhaField.setEchoChar(mostrarSenhaCheck.isSelected() ? (char) 0 : echoPadrao));

        KeyAdapter capsListener = new KeyAdapter()
        {   @Override public void keyReleased(KeyEvent e) { atualizaCaps(); }
            @Override public void keyPressed(KeyEvent e)  { atualizaCaps(); }
        };
        senhaField.addKeyListener(capsListener);
        senhaField.addActionListener(e -> entrar());
        usuarioField.addActionListener(e -> senhaField.requestFocusInWindow());
        portaField.addActionListener(e -> conectar(false));
        hostField.addActionListener(e -> conectar(false));

        aplicaIdioma();
        atualizaEstadoConexao();
    }

    private JPanel criaPainelEsquerdo()
    {   JPanel esq = new JPanel(new BorderLayout());
        esq.putClientProperty("vetcore.ignorarTema", Boolean.TRUE);
        esq.setBackground(new Color(18, 21, 34));
        esq.setBorder(BorderFactory.createEmptyBorder(44, 48, 44, 48));

        JPanel topo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        topo.setOpaque(false);
        JLabel logo = new JLabel(Icones.carregar("app"));
        JPanel titulos = new JPanel(new GridLayout(2, 1, 0, 2));
        titulos.setOpaque(false);
        JLabel nome = new JLabel("VetCore 2.0");
        nome.setFont(Tema.fonte(Font.BOLD, 26f));
        nome.setForeground(Color.WHITE);
        brandSubLabel.setFont(Tema.fonte(Font.PLAIN, 13f));
        brandSubLabel.setForeground(new Color(169, 177, 214));
        titulos.add(nome);
        titulos.add(brandSubLabel);
        topo.add(logo);
        topo.add(titulos);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.add(Box.createVerticalGlue());

        sloganLabel.setFont(Tema.fonte(Font.BOLD, 28f));
        sloganLabel.setForeground(Color.WHITE);
        descLabel.setFont(Tema.fonte(Font.PLAIN, 14f));
        descLabel.setForeground(new Color(180, 190, 222));

        centro.add(sloganLabel);
        centro.add(Box.createVerticalStrut(12));
        centro.add(descLabel);
        centro.add(Box.createVerticalStrut(28));
        centro.add(criaItemRecurso("agenda", rec1Label));
        centro.add(Box.createVerticalStrut(12));
        centro.add(criaItemRecurso("chat", rec2Label));
        centro.add(Box.createVerticalStrut(12));
        centro.add(criaItemRecurso("seguranca", rec3Label));
        centro.add(Box.createVerticalGlue());

        JLabel rodape = new JLabel("IMT • ECM251 • Linguagem de Programação I • 2026");
        rodape.setFont(Tema.fonte(Font.PLAIN, 12f));
        rodape.setForeground(new Color(120, 130, 165));

        esq.add(topo, BorderLayout.NORTH);
        esq.add(centro, BorderLayout.CENTER);
        esq.add(rodape, BorderLayout.SOUTH);
        return esq;
    }

    private JPanel criaItemRecurso(String icone, JLabel label)
    {   JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(520, 32));
        label.setIcon(Icones.carregar(icone));
        label.setIconTextGap(10);
        label.setFont(Tema.fonte(Font.PLAIN, 13.5f));
        label.setForeground(new Color(210, 218, 245));
        p.add(label);
        return p;
    }

    private JPanel criaPainelDireito()
    {   JPanel dir = new JPanel(new BorderLayout());
        dir.setBorder(BorderFactory.createEmptyBorder(18, 28, 18, 28));

        // Barra superior: idioma + tema
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barra.setOpaque(false);
        idiomaLabel.setIcon(Icones.carregar("idioma"));
        barra.add(idiomaLabel);
        barra.add(idiomaCombo);
        barra.add(temaButton);

        // Cartao central de conexao + login
        JPanel card = Tema.cartao(null);
        card.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        int y = 0;
        tituloLabel.setFont(Tema.fonte(Font.BOLD, 22f));
        g.gridx = 0; g.gridy = y++; g.gridwidth = 2;
        card.add(tituloLabel, g);

        subtituloLabel.putClientProperty("vetcore.tom", "suave");
        subtituloLabel.setFont(Tema.fonte(Font.PLAIN, 13f));
        g.gridy = y++; g.insets = new Insets(0, 4, 14, 4);
        card.add(subtituloLabel, g);

        // Bloco de conexao
        JPanel blocoSrv = new JPanel(new GridBagLayout());
        blocoSrv.putClientProperty("vetcore.papel", "alt");
        blocoSrv.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints sg = new GridBagConstraints();
        sg.insets = new Insets(3, 4, 3, 4);
        sg.fill = GridBagConstraints.HORIZONTAL;

        sg.gridx = 0; sg.gridy = 0; sg.weightx = 0; blocoSrv.add(hostLabel, sg);
        sg.gridx = 1; sg.weightx = 0.7; blocoSrv.add(hostField, sg);
        sg.gridx = 2; sg.weightx = 0; blocoSrv.add(portaLabel, sg);
        sg.gridx = 3; sg.weightx = 0.3; blocoSrv.add(portaField, sg);
        sg.gridx = 4; sg.weightx = 0; blocoSrv.add(conectarButton, sg);

        statusConexaoLabel.setFont(Tema.fonte(Font.BOLD, 12.5f));
        chaveLabel.putClientProperty("vetcore.tom", "suave");
        chaveLabel.setFont(Tema.fonte(Font.PLAIN, 11.5f));
        sg.gridx = 0; sg.gridy = 1; sg.gridwidth = 5; sg.weightx = 1;
        blocoSrv.add(statusConexaoLabel, sg);
        sg.gridy = 2;
        blocoSrv.add(chaveLabel, sg);

        g.gridy = y++; g.insets = new Insets(4, 4, 14, 4);
        card.add(blocoSrv, g);

        // Usuario e senha
        g.insets = new Insets(4, 4, 2, 4);
        g.gridy = y++; card.add(usuarioLabel, g);
        g.insets = new Insets(0, 4, 10, 4);
        g.gridy = y++; card.add(usuarioField, g);

        g.insets = new Insets(4, 4, 2, 4);
        g.gridy = y++; card.add(senhaLabel, g);
        g.insets = new Insets(0, 4, 4, 4);
        g.gridy = y++; card.add(senhaField, g);

        JPanel opSenha = new JPanel(new BorderLayout());
        opSenha.setOpaque(false);
        capsLabel.putClientProperty("vetcore.tom", "aviso");
        capsLabel.setFont(Tema.fonte(Font.BOLD, 11.5f));
        opSenha.add(mostrarSenhaCheck, BorderLayout.WEST);
        opSenha.add(capsLabel, BorderLayout.EAST);
        g.gridy = y++; g.insets = new Insets(0, 4, 6, 4);
        card.add(opSenha, g);

        erroLabel.putClientProperty("vetcore.tom", "perigo");
        erroLabel.setFont(Tema.fonte(Font.BOLD, 12.5f));
        g.gridy = y++; g.insets = new Insets(2, 4, 8, 4);
        card.add(erroLabel, g);

        entrarButton.setPreferredSize(new Dimension(220, 38));
        g.gridy = y++; g.insets = new Insets(4, 4, 10, 4);
        card.add(entrarButton, g);

        segurancaLabel.putClientProperty("vetcore.tom", "suave");
        segurancaLabel.setIcon(Icones.carregar("seguranca"));
        segurancaLabel.setFont(Tema.fonte(Font.PLAIN, 11.5f));
        g.gridy = y++; g.insets = new Insets(4, 4, 2, 4);
        card.add(segurancaLabel, g);

        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        GridBagConstraints wg = new GridBagConstraints();
        wg.fill = GridBagConstraints.HORIZONTAL;
        wg.weightx = 1.0;
        card.setMaximumSize(new Dimension(460, 560));
        card.setPreferredSize(new Dimension(440, 480));
        wrap.add(card, wg);

        dir.add(barra, BorderLayout.NORTH);
        dir.add(wrap, BorderLayout.CENTER);
        return dir;
    }

    private void atualizaCaps()
    {   try
        {   boolean caps = Toolkit.getDefaultToolkit().getLockingKeyState(KeyEvent.VK_CAPS_LOCK);
            capsLabel.setText(caps ? IdiomaCliente.get("login.capslock") : " ");
        }
        catch (UnsupportedOperationException e)
        {   capsLabel.setText(" ");
        }
    }

    public void conectar(boolean tentarLoginDepois)
    {   if (conectando)
            return;
        String host = hostField.getText().trim();
        int porta;
        try
        {   porta = Integer.parseInt(portaField.getText().trim());
        }
        catch (NumberFormatException e)
        {   erroLabel.setText(IdiomaCliente.get("erro.parametro"));
            return;
        }
        conectando = true;
        erroLabel.setText(" ");
        atualizaEstadoConexao();
        new SwingWorker<String, Void>()
        {   @Override
            protected String doInBackground()
            {   try
                {   app.getConexao().conectar(host, porta);
                    app.getPrefs().set("servidor.host", host);
                    app.getPrefs().set("servidor.porta", String.valueOf(porta));
                    return null;
                }
                catch (IOException e)
                {   return e.getMessage() == null ? e.toString() : e.getMessage();
                }
            }

            @Override
            protected void done()
            {   conectando = false;
                atualizaEstadoConexao();
                try
                {   String erro = get();
                    if (erro != null)
                        erroLabel.setText("<html>" + IdiomaCliente.get("erro.conectar") + ": " + erro + "</html>");
                    else if (tentarLoginDepois)
                        entrar();
                    else
                        usuarioField.requestFocusInWindow();
                }
                catch (Exception e)
                {   erroLabel.setText(IdiomaCliente.get("erro.interno"));
                }
            }
        }.execute();
    }

    private void entrar()
    {   if (autenticando)
            return;
        String login = usuarioField.getText().trim();
        char[] senhaChars = senhaField.getPassword();
        String senha = new String(senhaChars);
        java.util.Arrays.fill(senhaChars, '\0');

        if (login.isEmpty() || senha.isEmpty())
        {   erroLabel.setText(IdiomaCliente.get("login.preencha"));
            return;
        }
        if (!app.getConexao().estaConectado())
        {   conectar(true);
            return;
        }
        autenticando = true;
        entrarButton.setEnabled(false);
        erroLabel.setText(" ");
        new SwingWorker<Mensagem, Void>()
        {   @Override
            protected Mensagem doInBackground()
            {   return app.getConexao().requisitar("sessao.login", DadosMapa.params("login", login, "senha", senha));
            }

            @Override
            protected void done()
            {   autenticando = false;
                entrarButton.setEnabled(true);
                try
                {   Mensagem r = get();
                    if (r.isOk())
                    {   senhaField.setText("");
                        erroLabel.setText(" ");
                        app.aoLogar(DadosMapa.mapa(r.getDados()));
                    }
                    else
                    {   erroLabel.setText(IdiomaCliente.erro(r.getErro()));
                        senhaField.selectAll();
                        senhaField.requestFocusInWindow();
                    }
                }
                catch (Exception e)
                {   erroLabel.setText(IdiomaCliente.get("erro.interno"));
                }
            }
        }.execute();
    }

    public void limparCamposAoSair()
    {   senhaField.setText("");
        erroLabel.setText(" ");
        atualizaEstadoConexao();
        SwingUtilities.invokeLater(usuarioField::requestFocusInWindow);
    }

    public void atualizaEstadoConexao()
    {   boolean ok = app.getConexao().estaConectado();
        if (conectando)
        {   statusConexaoLabel.putClientProperty("vetcore.tom", "aviso");
            statusConexaoLabel.setForeground(Tema.aviso());
            statusConexaoLabel.setText(IdiomaCliente.get("login.conectando"));
            chaveLabel.setText(" ");
        }
        else if (ok)
        {   statusConexaoLabel.putClientProperty("vetcore.tom", "sucesso");
            statusConexaoLabel.setForeground(Tema.sucesso());
            statusConexaoLabel.setText("● " + IdiomaCliente.get("launcher.status.conectado",
                    app.getConexao().getHost() + ":" + app.getConexao().getPorta()));
            chaveLabel.setText(IdiomaCliente.get("launcher.chave", app.getConexao().getImpressaoDigital()));
        }
        else
        {   statusConexaoLabel.putClientProperty("vetcore.tom", "perigo");
            statusConexaoLabel.setForeground(Tema.perigo());
            statusConexaoLabel.setText("○ " + IdiomaCliente.get("login.desconectado"));
            chaveLabel.setText(IdiomaCliente.get("login.precisaConectar"));
        }
        conectarButton.setEnabled(!conectando);
    }

    public void aplicaIdioma()
    {   brandSubLabel.setText(IdiomaCliente.get("app.subtitulo"));
        sloganLabel.setText("<html>" + IdiomaCliente.get("login.slogan").replace("*", "") + "</html>");
        descLabel.setText("<html><body style='width:340px'>" + IdiomaCliente.get("login.descricao") + "</body></html>");
        rec1Label.setText(IdiomaCliente.get("login.recurso1"));
        rec2Label.setText(IdiomaCliente.get("login.recurso2"));
        rec3Label.setText(IdiomaCliente.get("login.recurso3"));

        tituloLabel.setText(IdiomaCliente.get("login.titulo"));
        subtituloLabel.setText(IdiomaCliente.get("login.subtitulo"));
        hostLabel.setText(IdiomaCliente.get("login.servidor") + ":");
        portaLabel.setText(IdiomaCliente.get("login.porta") + ":");
        conectarButton.setText(IdiomaCliente.get("login.conectar"));
        usuarioLabel.setText(IdiomaCliente.get("login.usuario"));
        senhaLabel.setText(IdiomaCliente.get("login.senha"));
        mostrarSenhaCheck.setText(IdiomaCliente.get("login.mostrar"));
        entrarButton.setText(IdiomaCliente.get("login.entrar"));
        segurancaLabel.setText(IdiomaCliente.get("login.seguranca"));
        idiomaLabel.setText(IdiomaCliente.get("launcher.idioma"));
        temaButton.setText(Tema.isEscuro() ? IdiomaCliente.get("config.claro") : IdiomaCliente.get("config.escuro"));
        idiomaCombo.setSelectedItem(IdiomaCliente.getIdioma());
        atualizaEstadoConexao();
    }
}

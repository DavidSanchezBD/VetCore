package com.vetcore.cliente;

import com.vetcore.cliente.rede.ConexaoServidor;
import com.vetcore.cliente.web.PonteHttp;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.DefaultListCellRenderer;

/**
 * Janela do aplicativo CLIENTE (Swing, codificada a mao).
 * O usuario escolhe o servidor, a porta e o idioma, conecta e abre a interface.
 * Ela continua aberta mostrando o estado da conexao e a chave do servidor.
 */
public class TelaCliente extends JFrame
{   private static final long serialVersionUID = 1L;
    private static final Color FUNDO = new Color(26, 27, 38);
    private static final Color AZUL = new Color(122, 162, 247);

    private final ConexaoServidor conexao;
    private final PonteHttp ponte;
    private final Preferencias prefs;

    private final JLabel tituloLabel = new JLabel();
    private final JLabel subtituloLabel = new JLabel();
    private final JLabel servidorLabel = new JLabel();
    private final JLabel portaLabel = new JLabel();
    private final JLabel idiomaLabel = new JLabel();
    private final JTextField hostField = new JTextField(14);
    private final JTextField portaField = new JTextField(5);
    private final JComboBox<Locale> idiomaCombo = new JComboBox<>(IdiomaCliente.SUPORTADOS);
    private final JLabel statusLabel = new JLabel();
    private final JLabel chaveLabel = new JLabel();
    private final JLabel enderecoLabel = new JLabel();
    private final JButton conectarButton = new JButton();
    private final JButton abrirButton = new JButton();
    private final JButton sairButton = new JButton();
    private final JMenu menuArquivo = new JMenu(), menuConexao = new JMenu(), menuIdioma = new JMenu(), menuAjuda = new JMenu();
    private final JMenuItem itemAbrir = new JMenuItem(), itemPasta = new JMenuItem(), itemSair = new JMenuItem(),
                            itemConectar = new JMenuItem(), itemDesconectar = new JMenuItem(), itemSobre = new JMenuItem();
    private final JRadioButtonMenuItem[] itensIdioma = new JRadioButtonMenuItem[IdiomaCliente.SUPORTADOS.length];
    private boolean conectando;

    public TelaCliente(ConexaoServidor conexao, PonteHttp ponte, Preferencias prefs)
    {   this.conexao = conexao;
        this.ponte = ponte;
        this.prefs = prefs;

        setJMenuBar(criaMenu());
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(criaCabecalho(), BorderLayout.NORTH);
        raiz.add(criaFormulario(), BorderLayout.CENTER);
        raiz.add(criaRodape(), BorderLayout.SOUTH);
        setContentPane(raiz);

        hostField.setText(prefs.get("servidor.host"));
        portaField.setText(String.valueOf(prefs.getPorta()));
        idiomaCombo.setSelectedItem(IdiomaCliente.getIdioma());
        conexao.aoMudarEstado(() -> SwingUtilities.invokeLater(this::atualizaEstado));

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {   @Override
            public void windowClosing(WindowEvent e)
            {   sair();
            }
        });
        aplicaIdioma();
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private JMenuBar criaMenu()
    {   JMenuBar barra = new JMenuBar();
        itemAbrir.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, ActionEvent.CTRL_MASK));
        itemAbrir.addActionListener(e -> Navegador.abrir(ponte.getUrl()));
        itemPasta.addActionListener(e -> Exportador.abrirPasta());
        itemSair.addActionListener(e -> sair());
        menuArquivo.add(itemAbrir);
        menuArquivo.add(itemPasta);
        menuArquivo.addSeparator();
        menuArquivo.add(itemSair);

        itemConectar.addActionListener(e -> conectar(false));
        itemDesconectar.addActionListener(e -> conexao.desconectar());
        menuConexao.add(itemConectar);
        menuConexao.add(itemDesconectar);

        ButtonGroup g = new ButtonGroup();
        for (int i = 0; i < IdiomaCliente.SUPORTADOS.length; i++)
        {   Locale l = IdiomaCliente.SUPORTADOS[i];
            itensIdioma[i] = new JRadioButtonMenuItem(IdiomaCliente.nomeNativo(l));
            itensIdioma[i].addActionListener(e -> trocaIdioma(l));
            g.add(itensIdioma[i]);
            menuIdioma.add(itensIdioma[i]);
        }

        itemSobre.addActionListener(e -> JOptionPane.showMessageDialog(this, IdiomaCliente.get("launcher.sobre"),
                                                                       itemSobre.getText(), JOptionPane.INFORMATION_MESSAGE));
        menuAjuda.add(itemSobre);

        barra.add(menuArquivo);
        barra.add(menuConexao);
        barra.add(menuIdioma);
        barra.add(menuAjuda);
        return barra;
    }

    private JPanel criaCabecalho()
    {   JPanel cab = new JPanel(new GridLayout(2, 1, 0, 4));
        cab.setBackground(FUNDO);
        cab.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        tituloLabel.setFont(tituloLabel.getFont().deriveFont(Font.BOLD, 22f));
        tituloLabel.setForeground(Color.WHITE);
        subtituloLabel.setForeground(new Color(169, 177, 214));
        cab.add(tituloLabel);
        cab.add(subtituloLabel);
        return cab;
    }

    private JPanel criaFormulario()
    {   JPanel campos = new JPanel(new GridLayout(3, 2, 10, 10));
        campos.add(servidorLabel);
        campos.add(hostField);
        campos.add(portaLabel);
        campos.add(portaField);
        campos.add(idiomaLabel);
        campos.add(idiomaCombo);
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
                trocaIdioma(l);
        });
        portaField.addActionListener(e -> conectar(true));
        hostField.addActionListener(e -> conectar(true));

        JPanel estado = new JPanel(new GridLayout(3, 1, 0, 4));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        chaveLabel.setForeground(new Color(90, 90, 110));
        enderecoLabel.setForeground(new Color(90, 90, 110));
        estado.add(statusLabel);
        estado.add(chaveLabel);
        estado.add(enderecoLabel);

        JPanel centro = new JPanel(new BorderLayout(0, 16));
        centro.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        centro.add(campos, BorderLayout.NORTH);
        centro.add(estado, BorderLayout.CENTER);
        return centro;
    }

    private JPanel criaRodape()
    {   JPanel rod = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        rod.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));
        conectarButton.setFont(conectarButton.getFont().deriveFont(Font.BOLD));
        conectarButton.addActionListener(e -> conectar(true));
        abrirButton.addActionListener(e -> Navegador.abrir(ponte.getUrl()));
        sairButton.addActionListener(e -> sair());
        rod.add(sairButton);
        rod.add(abrirButton);
        rod.add(conectarButton);
        getRootPane().setDefaultButton(conectarButton);
        return rod;
    }

    // ------------------------------------------------------------ acoes
    /** Conecta numa thread de fundo (SwingWorker) para a janela nao travar. */
    public void conectar(boolean abrirDepois)
    {   if (conectando)
            return;
        String host = hostField.getText().trim();
        int porta;
        try
        {   porta = Integer.parseInt(portaField.getText().trim());
        }
        catch (NumberFormatException e)
        {   JOptionPane.showMessageDialog(this, IdiomaCliente.get("erro.parametro"), IdiomaCliente.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
            return;
        }
        conectando = true;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        atualizaEstado();
        new SwingWorker<String, Void>()
        {   @Override
            protected String doInBackground()
            {   try
                {   conexao.conectar(host, porta);
                    prefs.set("servidor.host", host);
                    prefs.set("servidor.porta", String.valueOf(porta));
                    return null;
                }
                catch (IOException e)
                {   return e.getMessage() == null ? e.toString() : e.getMessage();
                }
            }

            @Override
            protected void done()
            {   conectando = false;
                setCursor(Cursor.getDefaultCursor());
                atualizaEstado();
                try
                {   String erro = get();
                    if (erro != null)
                        JOptionPane.showMessageDialog(TelaCliente.this, IdiomaCliente.get("launcher.erro", host + ":" + porta, erro),
                                                      IdiomaCliente.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
                    else if (abrirDepois)
                        Navegador.abrir(ponte.getUrl());
                }
                catch (Exception e)
                {   // nao acontece: doInBackground nao lanca
                }
            }
        }.execute();
    }

    private void trocaIdioma(Locale l)
    {   IdiomaCliente.setIdioma(l);
        prefs.set("idioma", l.toString());
        aplicaIdioma();
    }

    private void sair()
    {   if (JOptionPane.showConfirmDialog(this, IdiomaCliente.get("launcher.confirmaSair"), itemSair.getText(),
                                          JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
        {   conexao.desconectar();
            ponte.parar();
            System.exit(0);
        }
    }

    private void aplicaIdioma()
    {   setTitle(IdiomaCliente.get("launcher.titulo"));
        tituloLabel.setText("🐾  VetCore");
        subtituloLabel.setText(IdiomaCliente.get("launcher.subtitulo"));
        servidorLabel.setText(IdiomaCliente.get("launcher.servidor"));
        portaLabel.setText(IdiomaCliente.get("launcher.porta"));
        idiomaLabel.setText(IdiomaCliente.get("launcher.idioma"));
        conectarButton.setText(IdiomaCliente.get("launcher.conectar"));
        abrirButton.setText(IdiomaCliente.get("launcher.abrir"));
        sairButton.setText(IdiomaCliente.get("launcher.sair"));
        menuArquivo.setText(IdiomaCliente.get("launcher.menu.arquivo"));
        menuConexao.setText(IdiomaCliente.get("launcher.menu.conexao"));
        menuIdioma.setText(IdiomaCliente.get("launcher.idioma"));
        menuAjuda.setText(IdiomaCliente.get("launcher.menu.ajuda"));
        itemAbrir.setText(IdiomaCliente.get("launcher.abrir"));
        itemPasta.setText(IdiomaCliente.get("launcher.menu.pasta"));
        itemSair.setText(IdiomaCliente.get("launcher.sair"));
        itemConectar.setText(IdiomaCliente.get("launcher.conectar"));
        itemDesconectar.setText(IdiomaCliente.get("launcher.menu.desconectar"));
        itemSobre.setText(IdiomaCliente.get("launcher.menu.sobre"));
        for (int i = 0; i < itensIdioma.length; i++)
            itensIdioma[i].setSelected(IdiomaCliente.SUPORTADOS[i].equals(IdiomaCliente.getIdioma()));
        idiomaCombo.setSelectedItem(IdiomaCliente.getIdioma());
        atualizaEstado();
    }

    private void atualizaEstado()
    {   boolean ok = conexao.estaConectado();
        if (conectando)
        {   statusLabel.setForeground(new Color(200, 140, 0));
            statusLabel.setText("◌ " + IdiomaCliente.get("launcher.status.conectando"));
        }
        else if (ok)
        {   statusLabel.setForeground(new Color(30, 140, 70));
            statusLabel.setText("● " + IdiomaCliente.get("launcher.status.conectado", conexao.getHost() + ":" + conexao.getPorta()));
        }
        else
        {   statusLabel.setForeground(new Color(190, 40, 60));
            statusLabel.setText("○ " + IdiomaCliente.get("launcher.status.desconectado"));
        }
        chaveLabel.setText(ok ? IdiomaCliente.get("launcher.chave", conexao.getImpressaoDigital()) : " ");
        enderecoLabel.setText(IdiomaCliente.get("launcher.endereco", ponte.getUrl()));
        conectarButton.setEnabled(!conectando);
        abrirButton.setEnabled(ok);
        itemDesconectar.setEnabled(ok);
        abrirButton.setForeground(ok ? AZUL.darker() : Color.GRAY);
    }
}

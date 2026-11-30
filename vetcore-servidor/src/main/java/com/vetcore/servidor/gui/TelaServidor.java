package com.vetcore.servidor.gui;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.Protocolo;
import com.vetcore.comum.cripto.CryptoRSA;
import com.vetcore.comum.ui.Icones;
import com.vetcore.servidor.Configuracao;
import com.vetcore.servidor.Idioma;
import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.bd.InicializadorBD;
import com.vetcore.servidor.log.Auditoria;
import com.vetcore.servidor.rede.AtendenteCliente;
import com.vetcore.servidor.rede.ServidorVetCore;
import com.vetcore.servidor.rede.Sessao;
import com.vetcore.servidor.util.Datas;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Painel de controle do servidor, todo codificado a mao em Swing (sem GUI Builder).
 *
 * Recursos da aula usados aqui:
 *  - JMenuBar/JMenu/JMenuItem com atalhos e JRadioButtonMenuItem (idiomas);
 *  - JTable com AbstractTableModel (clientes conectados e auditoria);
 *  - JComboBox (idioma e filtro do log);
 *  - Dialogos: JOptionPane (confirmar, aviso, entrada de texto), JDialog proprio e JFileChooser;
 *  - javax.swing.Timer atualizando o "tempo no ar" (Duration entre LocalDateTime).
 */
public class TelaServidor extends JFrame
{   private static final long serialVersionUID = 1L;
    private static final Color AZUL_ESCURO = new Color(26, 27, 38);
    private static final Color ROXO = new Color(122, 162, 247);
    private static final Color VERDE = new Color(46, 160, 67);
    private static final Color VERMELHO = new Color(200, 50, 60);

    private final ServidorVetCore servidor;
    private final Configuracao config;
    private LocalDateTime noArDesde;

    // componentes que mudam de texto quando o idioma muda
    private final JLabel tituloLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JLabel detalheLabel = new JLabel();
    private final JLabel bancoLabel = new JLabel();
    private final JLabel portaLabel = new JLabel();
    private final JTextField portaField = new JTextField(5);
    private final JButton iniciarButton = new JButton();
    private final JButton pararButton = new JButton();
    private final JButton avisoButton = new JButton();
    private final JLabel idiomaLabel = new JLabel();
    private final JComboBox<Locale> idiomaCombo = new JComboBox<>(Idioma.SUPORTADOS);
    private final JTabbedPane abas = new JTabbedPane();
    private final JLabel filtroLabel = new JLabel();
    private final JComboBox<String> filtroCombo = new JComboBox<>();
    private final JTextField buscaField = new JTextField(18);
    private final JLabel rodapeLabel = new JLabel();

    private final ModeloClientes modeloClientes = new ModeloClientes();
    private final ModeloLog modeloLog = new ModeloLog();
    private final JTable tabelaClientes = new JTable(modeloClientes);
    private final JTable tabelaLog = new JTable(modeloLog);

    // menus
    private final JMenu menuServidor = new JMenu(), menuBanco = new JMenu(), menuClientes = new JMenu(),
                        menuRelatorios = new JMenu(), menuIdioma = new JMenu(), menuAjuda = new JMenu();
    private final JMenuItem itemIniciar = new JMenuItem(), itemParar = new JMenuItem(), itemSair = new JMenuItem(),
                            itemConfigBanco = new JMenuItem(), itemTestarBanco = new JMenuItem(),
                            itemAviso = new JMenuItem(), itemDesconectar = new JMenuItem(),
                            itemExportarLog = new JMenuItem(), itemPastaLogs = new JMenuItem(), itemSobre = new JMenuItem();
    private final List<JRadioButtonMenuItem> itensIdioma = new ArrayList<>();

    public TelaServidor(ServidorVetCore servidor, Configuracao config)
    {   this.servidor = servidor;
        this.config = config;

        setIconImage(Icones.imagem("app"));
        setJMenuBar(criaMenu());
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(criaCabecalho(), BorderLayout.NORTH);
        raiz.add(criaCentro(), BorderLayout.CENTER);
        raiz.add(criaRodape(), BorderLayout.SOUTH);
        setContentPane(raiz);

        // eventos vindos de outras threads -> atualiza a tela na thread do Swing
        servidor.aoMudar(() -> SwingUtilities.invokeLater(this::atualizaEstado));
        Auditoria.aoRegistrar(r -> SwingUtilities.invokeLater(() -> modeloLog.adiciona(r)));
        Idioma.aoMudar(this::aplicaIdioma);
        modeloLog.carrega(Auditoria.recentes());

        // relogio: atualiza tempo no ar e a coluna "ha quanto tempo" a cada segundo
        new Timer(1000, e -> { atualizaTempo(); modeloClientes.fireTableRowsUpdated(0, Math.max(0, modeloClientes.getRowCount() - 1)); }).start();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {   @Override
            public void windowClosing(WindowEvent e)
            {   sair();
            }
        });
        aplicaIdioma();
        setSize(1060, 660);
        setMinimumSize(new Dimension(860, 520));
        setLocationRelativeTo(null);
    }

    // =====================================================================
    //  Montagem da tela
    // =====================================================================

    private JMenuBar criaMenu()
    {   JMenuBar barra = new JMenuBar();

        menuServidor.setMnemonic(KeyEvent.VK_S);
        itemIniciar.setIcon(Icones.carregar("iniciar"));
        itemParar.setIcon(Icones.carregar("parar"));
        itemSair.setIcon(Icones.carregar("sair"));
        itemIniciar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK));
        itemParar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK));
        itemSair.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        itemIniciar.addActionListener(e -> iniciar());
        itemParar.addActionListener(e -> parar());
        itemSair.addActionListener(e -> sair());
        menuServidor.add(itemIniciar);
        menuServidor.add(itemParar);
        menuServidor.addSeparator();
        menuServidor.add(itemSair);

        menuBanco.setMnemonic(KeyEvent.VK_B);
        itemConfigBanco.setIcon(Icones.carregar("banco"));
        itemConfigBanco.addActionListener(e -> configurarBanco());
        itemTestarBanco.addActionListener(e -> testarBanco());
        menuBanco.add(itemConfigBanco);
        menuBanco.add(itemTestarBanco);

        menuClientes.setMnemonic(KeyEvent.VK_C);
        itemAviso.setIcon(Icones.carregar("aviso"));
        itemAviso.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK));
        itemAviso.addActionListener(e -> enviarAviso());
        itemDesconectar.setIcon(Icones.carregar("excluir"));
        itemDesconectar.addActionListener(e -> desconectarSelecionado());
        menuClientes.add(itemAviso);
        menuClientes.add(itemDesconectar);

        menuRelatorios.setMnemonic(KeyEvent.VK_R);
        itemExportarLog.setIcon(Icones.carregar("exportar"));
        itemExportarLog.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        itemExportarLog.addActionListener(e -> exportarLog());
        itemPastaLogs.addActionListener(e -> abrirPastaLogs());
        menuRelatorios.add(itemExportarLog);
        menuRelatorios.add(itemPastaLogs);

        menuIdioma.setMnemonic(KeyEvent.VK_D);
        ButtonGroup grupo = new ButtonGroup();
        for (Locale l : Idioma.SUPORTADOS)
        {   JRadioButtonMenuItem item = new JRadioButtonMenuItem(Idioma.nomeNativo(l));
            item.setSelected(l.equals(Idioma.getIdioma()));
            item.addActionListener(e -> trocaIdioma(l));
            grupo.add(item);
            itensIdioma.add(item);
            menuIdioma.add(item);
        }

        menuAjuda.setMnemonic(KeyEvent.VK_A);
        itemSobre.addActionListener(e -> sobre());
        menuAjuda.add(itemSobre);

        barra.add(menuServidor);
        barra.add(menuBanco);
        barra.add(menuClientes);
        barra.add(menuRelatorios);
        barra.add(menuIdioma);
        barra.add(menuAjuda);
        return barra;
    }

    private JPanel criaCabecalho()
    {   JPanel cab = new JPanel(new BorderLayout(16, 0));
        cab.setBackground(AZUL_ESCURO);
        cab.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel textos = new JPanel(new GridLayout(3, 1, 0, 2));
        textos.setOpaque(false);
        tituloLabel.setFont(tituloLabel.getFont().deriveFont(Font.BOLD, 20f));
        tituloLabel.setForeground(Color.WHITE);
        tituloLabel.setIcon(Icones.carregar("app-20"));
        tituloLabel.setIconTextGap(10);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        detalheLabel.setForeground(new Color(169, 177, 214));
        detalheLabel.setIcon(Icones.carregar("seguranca"));
        detalheLabel.setIconTextGap(6);
        bancoLabel.setForeground(new Color(169, 177, 214));
        bancoLabel.setIcon(Icones.carregar("banco"));
        bancoLabel.setIconTextGap(6);
        textos.add(tituloLabel);
        textos.add(statusLabel);
        textos.add(detalheLabel);

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controles.setOpaque(false);
        portaLabel.setForeground(Color.WHITE);
        idiomaLabel.setForeground(Color.WHITE);
        portaField.setText(config.get("servidor.porta"));
        iniciarButton.setIcon(Icones.carregar("iniciar"));
        pararButton.setIcon(Icones.carregar("parar"));
        avisoButton.setIcon(Icones.carregar("aviso"));
        iniciarButton.addActionListener(e -> iniciar());
        pararButton.addActionListener(e -> parar());
        avisoButton.addActionListener(e -> enviarAviso());
        idiomaCombo.setSelectedItem(Idioma.getIdioma());
        idiomaCombo.setRenderer(new DefaultTableCellRendererLista());
        idiomaCombo.addActionListener(e ->
        {   Locale l = (Locale) idiomaCombo.getSelectedItem();
            if (l != null && !l.equals(Idioma.getIdioma()))
                trocaIdioma(l);
        });
        controles.add(portaLabel);
        controles.add(portaField);
        controles.add(iniciarButton);
        controles.add(pararButton);
        controles.add(avisoButton);
        controles.add(idiomaLabel);
        controles.add(idiomaCombo);

        JPanel direita = new JPanel(new BorderLayout(0, 8));
        direita.setOpaque(false);
        direita.add(controles, BorderLayout.NORTH);
        bancoLabel.setHorizontalAlignment(JLabel.RIGHT);
        direita.add(bancoLabel, BorderLayout.SOUTH);

        cab.add(textos, BorderLayout.CENTER);
        cab.add(direita, BorderLayout.EAST);
        return cab;
    }

    private JTabbedPane criaCentro()
    {   // ---- aba 1: clientes conectados
        tabelaClientes.setRowHeight(26);
        tabelaClientes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelaClientes.setFillsViewportHeight(true);
        tabelaClientes.getTableHeader().setReorderingAllowed(false);
        JPanel abaClientes = new JPanel(new BorderLayout());
        abaClientes.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        abaClientes.add(new JScrollPane(tabelaClientes), BorderLayout.CENTER);

        // ---- aba 2: auditoria (log)
        tabelaLog.setRowHeight(24);
        tabelaLog.setFillsViewportHeight(true);
        tabelaLog.setAutoCreateRowSorter(true);
        tabelaLog.getTableHeader().setReorderingAllowed(false);
        tabelaLog.setDefaultRenderer(Object.class, new RenderizadorLog());
        filtroCombo.addActionListener(e -> modeloLog.filtra(filtroCombo.getSelectedIndex(), buscaField.getText()));
        buscaField.getDocument().addDocumentListener(new DocumentListener()
        {   public void insertUpdate(DocumentEvent e)  { modeloLog.filtra(filtroCombo.getSelectedIndex(), buscaField.getText()); }
            public void removeUpdate(DocumentEvent e)  { modeloLog.filtra(filtroCombo.getSelectedIndex(), buscaField.getText()); }
            public void changedUpdate(DocumentEvent e) { }
        });
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(filtroLabel);
        filtros.add(filtroCombo);
        filtros.add(new JLabel(Icones.carregar("buscar")));
        filtros.add(buscaField);
        JPanel abaLog = new JPanel(new BorderLayout());
        abaLog.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
        abaLog.add(filtros, BorderLayout.NORTH);
        abaLog.add(new JScrollPane(tabelaLog), BorderLayout.CENTER);

        abas.addTab("", Icones.carregar("tutores"), abaClientes);
        abas.addTab("", Icones.carregar("auditoria"), abaLog);
        return abas;
    }

    private JPanel criaRodape()
    {   JPanel rod = new JPanel(new BorderLayout());
        rod.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        rodapeLabel.setForeground(new Color(100, 100, 120));
        rod.add(rodapeLabel, BorderLayout.WEST);
        return rod;
    }

    // =====================================================================
    //  Idioma
    // =====================================================================

    private void trocaIdioma(Locale l)
    {   Idioma.setIdioma(l);
        config.set("idioma", l.toString());
        try
        {   config.salvar();
        }
        catch (IOException e)
        {   // nao impede a troca
        }
    }

    private void aplicaIdioma()
    {   setTitle(Idioma.get("app.titulo"));
        tituloLabel.setText(Idioma.get("app.titulo"));
        portaLabel.setText(Idioma.get("cab.porta"));
        iniciarButton.setText(Idioma.get("menu.iniciar"));
        pararButton.setText(Idioma.get("menu.parar"));
        avisoButton.setText(Idioma.get("menu.aviso"));
        idiomaLabel.setText(Idioma.get("menu.idioma"));
        menuServidor.setText(Idioma.get("menu.servidor"));
        menuBanco.setText(Idioma.get("menu.banco"));
        menuClientes.setText(Idioma.get("menu.clientes"));
        menuRelatorios.setText(Idioma.get("menu.relatorios"));
        menuIdioma.setText(Idioma.get("menu.idioma"));
        menuAjuda.setText(Idioma.get("menu.ajuda"));
        itemIniciar.setText(Idioma.get("menu.iniciar"));
        itemParar.setText(Idioma.get("menu.parar"));
        itemSair.setText(Idioma.get("menu.sair"));
        itemConfigBanco.setText(Idioma.get("menu.configBanco"));
        itemTestarBanco.setText(Idioma.get("menu.testarBanco"));
        itemAviso.setText(Idioma.get("menu.aviso") + "...");
        itemDesconectar.setText(Idioma.get("menu.desconectar"));
        itemExportarLog.setText(Idioma.get("menu.exportarLog"));
        itemPastaLogs.setText(Idioma.get("menu.pastaLogs"));
        itemSobre.setText(Idioma.get("menu.sobre"));
        for (int i = 0; i < itensIdioma.size(); i++)
            itensIdioma.get(i).setSelected(Idioma.SUPORTADOS[i].equals(Idioma.getIdioma()));
        idiomaCombo.setSelectedItem(Idioma.getIdioma());
        abas.setTitleAt(0, Idioma.get("aba.clientes"));
        abas.setTitleAt(1, Idioma.get("aba.auditoria"));
        filtroLabel.setText(Idioma.get("log.filtro"));
        int sel = Math.max(0, filtroCombo.getSelectedIndex());
        filtroCombo.removeAllItems();
        for (String k : new String[] { "log.todos", "log.info", "log.dados", "log.seguranca", "log.erro" })
            filtroCombo.addItem(Idioma.get(k));
        filtroCombo.setSelectedIndex(sel);
        modeloClientes.fireTableStructureChanged();
        modeloLog.fireTableStructureChanged();
        ajustaColunas();
        atualizaEstado();
    }

    private void ajustaColunas()
    {   int[] larguraLog = { 140, 150, 90, 90, 160, 420 };
        for (int i = 0; i < larguraLog.length && i < tabelaLog.getColumnCount(); i++)
            tabelaLog.getColumnModel().getColumn(i).setPreferredWidth(larguraLog[i]);
        int[] larguraCli = { 150, 110, 110, 140, 90, 90, 160 };
        for (int i = 0; i < larguraCli.length && i < tabelaClientes.getColumnCount(); i++)
            tabelaClientes.getColumnModel().getColumn(i).setPreferredWidth(larguraCli[i]);
    }

    // =====================================================================
    //  Acoes
    // =====================================================================

    /** Testa o banco, prepara as tabelas e abre o ServerSocket. */
    public void iniciar()
    {   if (servidor.estaRodando())
            return;
        int porta;
        try
        {   porta = Integer.parseInt(portaField.getText().trim());
            if (porta < 1 || porta > 65535)
                throw new NumberFormatException();
        }
        catch (NumberFormatException e)
        {   JOptionPane.showMessageDialog(this, Idioma.get("erro.porta"), Idioma.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
            return;
        }
        try
        {   bancoLabel.setText(Idioma.get("banco.conectando"));
            String versao = ConexaoBD.testar();
            InicializadorBD.preparar(msg -> Auditoria.info("BANCO", msg));
            bancoLabel.setText(versao + "  •  " + config.get("db.host") + ":" + config.get("db.porta") + "/" + config.get("db.nome"));
        }
        catch (SQLException | IOException e)
        {   bancoLabel.setText(Idioma.get("banco.semConexao"));
            Auditoria.registrar("servidor", "-", Auditoria.Tipo.ERRO, "BANCO", e.getMessage());
            int op = JOptionPane.showConfirmDialog(this, Idioma.get("banco.perguntaConfigurar", e.getMessage()),
                                                   Idioma.get("comum.erro"), JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
            if (op == JOptionPane.YES_OPTION && new DialogoBanco(this, config).mostrar())
                iniciar();
            return;
        }
        try
        {   servidor.iniciar(porta);
            noArDesde = LocalDateTime.now();
            if (!String.valueOf(porta).equals(config.get("servidor.porta")))
            {   config.set("servidor.porta", String.valueOf(porta));
                config.salvar();
            }
        }
        catch (IOException e)
        {   JOptionPane.showMessageDialog(this, Idioma.get("erro.portaOcupada", porta, e.getMessage()),
                                          Idioma.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
        }
        atualizaEstado();
    }

    private void parar()
    {   if (!servidor.estaRodando())
            return;
        int n = servidor.getClientes().size();
        if (n > 0 && JOptionPane.showConfirmDialog(this, Idioma.get("confirma.parar", n), Idioma.get("menu.parar"),
                                                   JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION)
            return;
        servidor.parar();
        noArDesde = null;
        atualizaEstado();
    }

    private void sair()
    {   int op = JOptionPane.showConfirmDialog(this, Idioma.get("confirma.sair"), Idioma.get("menu.sair"),
                                               JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (op == JOptionPane.YES_OPTION)
        {   servidor.parar();
            System.exit(0);
        }
    }

    private void configurarBanco()
    {   boolean rodando = servidor.estaRodando();
        if (new DialogoBanco(this, config).mostrar())
        {   Auditoria.info("BANCO", "Configuracao do banco alterada");
            if (!rodando)
                iniciar();
            else
                testarBanco();
        }
    }

    private void testarBanco()
    {   try
        {   String v = ConexaoBD.testar();
            JOptionPane.showMessageDialog(this, Idioma.get("banco.ok", v), Idioma.get("menu.testarBanco"), JOptionPane.INFORMATION_MESSAGE);
        }
        catch (SQLException e)
        {   JOptionPane.showMessageDialog(this, Idioma.get("banco.falhou") + "\n" + e.getMessage(),
                                          Idioma.get("menu.testarBanco"), JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Aviso digitado aqui aparece na hora, como notificacao, em todos os clientes. */
    private void enviarAviso()
    {   if (!servidor.estaRodando())
        {   JOptionPane.showMessageDialog(this, Idioma.get("erro.parado"));
            return;
        }
        String texto = JOptionPane.showInputDialog(this, Idioma.get("aviso.pergunta"), Idioma.get("menu.aviso"), JOptionPane.PLAIN_MESSAGE);
        if (texto == null || texto.isBlank())
            return;
        java.util.LinkedHashMap<String, Object> d = new java.util.LinkedHashMap<>();
        d.put("texto", texto.trim());
        d.put("enviadoEm", Datas.iso(LocalDateTime.now()));
        servidor.broadcast(Mensagem.evento(Protocolo.EV_AVISO, d), null);
        Auditoria.registrar("servidor", "admin-servidor", Auditoria.Tipo.INFO, "AVISO", texto.trim());
    }

    private void desconectarSelecionado()
    {   int linha = tabelaClientes.getSelectedRow();
        if (linha < 0)
        {   JOptionPane.showMessageDialog(this, Idioma.get("erro.selecione"));
            return;
        }
        AtendenteCliente a = modeloClientes.get(linha);
        if (JOptionPane.showConfirmDialog(this, Idioma.get("confirma.desconectar", a.getSessao().getOrigem()),
                                          Idioma.get("menu.desconectar"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
        {   a.enviar(Mensagem.evento(Protocolo.EV_DESCONECTAR, "servidor.desconectou"));
            a.fechar();
        }
    }

    /** Exporta as linhas visiveis do log para um arquivo texto escolhido no JFileChooser. */
    private void exportarLog()
    {   JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("auditoria-exportada-" + java.time.LocalDate.now() + ".txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        File f = fc.getSelectedFile();
        try (Formatter output = new Formatter(f, StandardCharsets.UTF_8.name()))
        {   output.format("VetCore - auditoria exportada em %s%n%n", LocalDateTime.now().format(Datas.LOG));
            for (int i = 0; i < tabelaLog.getRowCount(); i++)
            {   int m = tabelaLog.convertRowIndexToModel(i);
                for (int c = 0; c < modeloLog.getColumnCount(); c++)
                    output.format("%s%s", c == 0 ? "" : " | ", modeloLog.getValueAt(m, c));
                output.format("%n");
            }
            JOptionPane.showMessageDialog(this, Idioma.get("log.exportado", tabelaLog.getRowCount(), f.getAbsolutePath()));
        }
        catch (FileNotFoundException | java.io.UnsupportedEncodingException e)
        {   JOptionPane.showMessageDialog(this, e.getMessage(), Idioma.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void abrirPastaLogs()
    {   try
        {   Auditoria.getPasta().mkdirs();
            Desktop.getDesktop().open(Auditoria.getPasta());
        }
        catch (IOException | UnsupportedOperationException e)
        {   JOptionPane.showMessageDialog(this, Auditoria.getPasta().getAbsolutePath());
        }
    }

    private void sobre()
    {   JOptionPane.showMessageDialog(this, Idioma.get("sobre.texto", CryptoRSA.impressaoDigital(servidor.getRsa().getChavePublica())),
                                      Idioma.get("menu.sobre"), JOptionPane.INFORMATION_MESSAGE);
    }

    // =====================================================================
    //  Estado
    // =====================================================================

    private void atualizaEstado()
    {   boolean rodando = servidor.estaRodando();
        statusLabel.setForeground(rodando ? new Color(158, 206, 106) : new Color(247, 118, 142));
        statusLabel.setText((rodando ? "● " : "○ ") + (rodando ? Idioma.get("status.rodando", servidor.getPorta())
                                                               : Idioma.get("status.parado")));
        detalheLabel.setText(Idioma.get("status.chave", CryptoRSA.impressaoDigital(servidor.getRsa().getChavePublica())));
        iniciarButton.setEnabled(!rodando);
        itemIniciar.setEnabled(!rodando);
        pararButton.setEnabled(rodando);
        itemParar.setEnabled(rodando);
        avisoButton.setEnabled(rodando);
        portaField.setEnabled(!rodando);
        modeloClientes.atualiza(servidor.getClientes());
        atualizaTempo();
    }

    private void atualizaTempo()
    {   int n = modeloClientes.getRowCount();
        String tempo = "-";
        if (noArDesde != null && servidor.estaRodando())
        {   Duration d = Duration.between(noArDesde, LocalDateTime.now());
            tempo = String.format("%02d:%02d:%02d", d.toHours(), d.toMinutesPart(), d.toSecondsPart());
        }
        rodapeLabel.setText(Idioma.get("rodape", n, tempo, modeloLog.getRowCount()));
    }

    // =====================================================================
    //  Modelos das JTables
    // =====================================================================

    /** Tabela de clientes conectados. */
    private static class ModeloClientes extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<AtendenteCliente> linhas = new ArrayList<>();

        void atualiza(List<AtendenteCliente> nova)
        {   linhas = nova;
            fireTableDataChanged();
        }

        AtendenteCliente get(int i)                 { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 7; }

        @Override
        public String getColumnName(int c)
        {   return Idioma.get(new String[] { "col.origem", "col.usuario", "col.perfil", "col.conectado",
                                             "col.tempo", "col.requisicoes", "col.ultimo" }[c]);
        }

        @Override
        public Object getValueAt(int l, int c)
        {   if (l >= linhas.size())
                return "";
            Sessao s = linhas.get(l).getSessao();
            switch (c)
            {   case 0: return s.getOrigem();
                case 1: return s.logado() ? s.getUsuario().getNome() : Idioma.get("col.naoLogado");
                case 2: return s.logado() ? s.getUsuario().getPerfil().name() : "-";
                case 3: return Datas.porExtenso(s.getConectadoEm(), Idioma.getIdioma());
                case 4:
                {   Duration d = Duration.between(s.getConectadoEm(), LocalDateTime.now());
                    return String.format("%02d:%02d:%02d", d.toHours(), d.toMinutesPart(), d.toSecondsPart());
                }
                case 5: return s.getRequisicoes();
                default: return s.getUltimoComando();
            }
        }
    }

    /** Tabela da auditoria, com filtro por tipo (JComboBox) e busca. */
    private static class ModeloLog extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private final List<Auditoria.Registro> todos = new ArrayList<>();
        private List<Auditoria.Registro> visiveis = new ArrayList<>();
        private int filtro;
        private String busca = "";

        void carrega(List<Auditoria.Registro> lista)
        {   todos.clear();
            todos.addAll(lista);
            aplicaFiltro();
        }

        void adiciona(Auditoria.Registro r)
        {   todos.add(r);
            if (todos.size() > 3000)
                todos.remove(0);
            aplicaFiltro();
        }

        void filtra(int tipo, String texto)
        {   filtro = Math.max(0, tipo);
            busca = texto == null ? "" : texto.trim().toLowerCase();
            aplicaFiltro();
        }

        private void aplicaFiltro()
        {   List<Auditoria.Registro> v = new ArrayList<>();
            for (int i = todos.size() - 1; i >= 0; i--)          // mais recentes primeiro
            {   Auditoria.Registro r = todos.get(i);
                if (filtro > 0 && r.tipo.ordinal() != filtro - 1)
                    continue;
                if (!busca.isEmpty() && !(r.usuario + " " + r.acao + " " + r.detalhe + " " + r.origem).toLowerCase().contains(busca))
                    continue;
                v.add(r);
            }
            visiveis = v;
            fireTableDataChanged();
        }

        Auditoria.Tipo tipoDa(int linha)            { return visiveis.get(linha).tipo; }
        @Override public int getRowCount()          { return visiveis.size(); }
        @Override public int getColumnCount()       { return 6; }

        @Override
        public String getColumnName(int c)
        {   return Idioma.get(new String[] { "col.quando", "col.origem", "col.usuario", "col.tipo", "col.acao", "col.detalhe" }[c]);
        }

        @Override
        public Object getValueAt(int l, int c)
        {   Auditoria.Registro r = visiveis.get(l);
            switch (c)
            {   case 0: return r.quando.format(Datas.LOG);
                case 1: return r.origem;
                case 2: return r.usuario;
                case 3: return r.tipo.name();
                case 4: return r.acao;
                default: return r.detalhe;
            }
        }
    }

    /** Pinta a coluna "tipo" de cada linha do log com uma cor. */
    private class RenderizadorLog extends DefaultTableCellRenderer
    {   private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int l, int c)
        {   Component comp = super.getTableCellRendererComponent(t, v, sel, foco, l, c);
            if (!sel)
            {   comp.setForeground(Color.DARK_GRAY);
                if (t.convertColumnIndexToModel(c) == 3)
                {   Auditoria.Tipo tipo = modeloLog.tipoDa(t.convertRowIndexToModel(l));
                    comp.setForeground(tipo == Auditoria.Tipo.ERRO ? VERMELHO : tipo == Auditoria.Tipo.SEGURANCA ? new Color(170, 100, 0)
                                     : tipo == Auditoria.Tipo.DADOS ? ROXO.darker() : VERDE);
                    ((JLabel) comp).setFont(comp.getFont().deriveFont(Font.BOLD));
                }
            }
            return comp;
        }
    }

    /** Mostra o nome do idioma (em vez de "pt_BR") dentro do JComboBox. */
    private static class DefaultTableCellRendererLista extends javax.swing.DefaultListCellRenderer
    {   private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index, boolean sel, boolean foco)
        {   super.getListCellRendererComponent(list, value, index, sel, foco);
            if (value instanceof Locale)
                setText(Idioma.nomeNativo((Locale) value));
            return this;
        }
    }
}

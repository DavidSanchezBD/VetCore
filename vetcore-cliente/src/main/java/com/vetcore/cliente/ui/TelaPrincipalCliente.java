package com.vetcore.cliente.ui;

import com.vetcore.cliente.Exportador;
import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.cliente.Preferencias;
import com.vetcore.cliente.rede.ConexaoServidor;
import com.vetcore.comum.Mensagem;
import com.vetcore.comum.Protocolo;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Janela principal do Cliente VetCore 2.0 (100% Java Swing, codificada a mao).
 *
 * Recursos da aula reunidos aqui:
 *  - JFrame com ImageIcon (aula 14);
 *  - JMenuBar / JMenu / JMenuItem / JRadioButtonMenuItem com atalhos e mnemonicos;
 *  - CardLayout alternando entre a tela de Login e os 8 modulos clinicos;
 *  - SwingWorker para requisicoes no socket cifrado sem travar a interface;
 *  - Eventos em tempo real (chat, avisos do servidor, presenca, atualizacao de dados).
 */
public class TelaPrincipalCliente extends JFrame
{   private static final long serialVersionUID = 1L;

    public static final String ROTA_PAINEL        = "painel";
    public static final String ROTA_AGENDA        = "agenda";
    public static final String ROTA_PACIENTES     = "pacientes";
    public static final String ROTA_TUTORES       = "tutores";
    public static final String ROTA_VETERINARIOS  = "veterinarios";
    public static final String ROTA_CHAT          = "chat";
    public static final String ROTA_USUARIOS      = "usuarios";
    public static final String ROTA_CONFIG        = "configuracoes";

    private final ConexaoServidor conexao;
    private final Preferencias prefs;

    private Map<String, Object> dadosSessao = Map.of();
    private Map<String, Object> usuarioAtual = Map.of();
    private List<Map<String, Object>> usuariosOnline = new ArrayList<>();
    private String rotaAtual = ROTA_PAINEL;
    private boolean logado;

    // Raiz: alterna entre "login" e "app"
    private final CardLayout raizCards = new CardLayout();
    private final JPanel raizPanel = new JPanel(raizCards);
    private final PainelLogin painelLogin;

    // Area logada: sidebar + header + cards dos 8 modulos + barra de status
    private final CardLayout moduloCards = new CardLayout();
    private final JPanel moduloPanel = new JPanel(moduloCards);
    private final Map<String, PainelModulo> modulos = new LinkedHashMap<>();
    private final Map<String, JButton> botoesNav = new LinkedHashMap<>();

    private PainelInicio painelInicio;
    private PainelAgenda painelAgenda;
    private PainelPacientes painelPacientes;
    private PainelTutores painelTutores;
    private PainelVeterinarios painelVeterinarios;
    private PainelChat painelChat;
    private PainelUsuarios painelUsuarios;
    private PainelConfiguracoes painelConfig;

    // Cabecalho / barra lateral / rodape
    private final JLabel usuarioNomeLabel = new JLabel();
    private final JLabel usuarioPerfilLabel = new JLabel();
    private final JLabel tituloPaginaLabel = new JLabel();
    private final JLabel onlineLabel = new JLabel();
    private final JLabel seguroLabel = new JLabel();
    private final JLabel notificacaoLabel = new JLabel(" ");
    private final JButton botaoLogout = Tema.botaoSecundario("");

    // Menus
    private final JMenu menuArquivo = new JMenu(), menuConexao = new JMenu(), menuExibir = new JMenu(),
                        menuIdioma = new JMenu(), menuAjuda = new JMenu();
    private final JMenuItem itemPasta = new JMenuItem(), itemLogout = new JMenuItem(), itemSair = new JMenuItem(),
                            itemReconectar = new JMenuItem(), itemDesconectar = new JMenuItem(),
                            itemTema = new JMenuItem(), itemAtualizar = new JMenuItem(), itemSobre = new JMenuItem();
    private final JRadioButtonMenuItem[] itensIdioma = new JRadioButtonMenuItem[IdiomaCliente.SUPORTADOS.length];

    public TelaPrincipalCliente(ConexaoServidor conexao, Preferencias prefs)
    {   this.conexao = conexao;
        this.prefs = prefs;
        this.painelLogin = new PainelLogin(this);

        setIconImage(Icones.imagem("app"));
        setJMenuBar(criaMenu());

        raizPanel.add(painelLogin, "login");
        raizPanel.add(criaAreaLogada(), "app");
        setContentPane(raizPanel);

        conexao.aoMudarEstado(() -> SwingUtilities.invokeLater(this::aoMudarConexao));
        conexao.aoReceberEvento(m -> SwingUtilities.invokeLater(() -> aoEventoServidor(m)));
        IdiomaCliente.aoMudar(() -> SwingUtilities.invokeLater(this::aplicaIdioma));
        Tema.aoMudar(() -> SwingUtilities.invokeLater(this::aplicaTema));

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {   @Override
            public void windowClosing(WindowEvent e)
            {   sair();
            }
        });

        aplicaIdioma();
        aplicaTema();
        setSize(1240, 780);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
    }

    // =====================================================================
    //  Menu e Layout
    // =====================================================================

    private JMenuBar criaMenu()
    {   JMenuBar barra = new JMenuBar();

        menuArquivo.setMnemonic(KeyEvent.VK_A);
        itemPasta.setIcon(Icones.carregar("exportar"));
        itemPasta.addActionListener(e -> Exportador.abrirPasta());
        itemLogout.setIcon(Icones.carregar("sair"));
        itemLogout.addActionListener(e -> fazerLogout(true));
        itemSair.setIcon(Icones.carregar("excluir"));
        itemSair.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        itemSair.addActionListener(e -> sair());
        menuArquivo.add(itemPasta);
        menuArquivo.add(itemLogout);
        menuArquivo.addSeparator();
        menuArquivo.add(itemSair);

        menuConexao.setMnemonic(KeyEvent.VK_C);
        itemReconectar.setIcon(Icones.carregar("servidor"));
        itemReconectar.addActionListener(e -> reconectar());
        itemDesconectar.setIcon(Icones.carregar("parar"));
        itemDesconectar.addActionListener(e ->
        {   if (logado)
                fazerLogout(false);
            conexao.desconectar();
        });
        menuConexao.add(itemReconectar);
        menuConexao.add(itemDesconectar);

        menuExibir.setMnemonic(KeyEvent.VK_E);
        itemAtualizar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        itemAtualizar.addActionListener(e -> recarregarAtual());
        itemTema.setIcon(Icones.carregar("tema"));
        itemTema.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK));
        itemTema.addActionListener(e -> alternarTema());
        menuExibir.add(itemAtualizar);
        menuExibir.add(itemTema);

        menuIdioma.setMnemonic(KeyEvent.VK_I);
        ButtonGroup grupo = new ButtonGroup();
        for (int i = 0; i < IdiomaCliente.SUPORTADOS.length; i++)
        {   Locale l = IdiomaCliente.SUPORTADOS[i];
            itensIdioma[i] = new JRadioButtonMenuItem(IdiomaCliente.nomeNativo(l));
            itensIdioma[i].addActionListener(e -> trocarIdioma(l));
            grupo.add(itensIdioma[i]);
            menuIdioma.add(itensIdioma[i]);
        }

        menuAjuda.setMnemonic(KeyEvent.VK_J);
        itemSobre.setIcon(Icones.carregar("app-20"));
        itemSobre.addActionListener(e -> JOptionPane.showMessageDialog(
                this, IdiomaCliente.get("launcher.sobre"), itemSobre.getText(), JOptionPane.INFORMATION_MESSAGE));
        menuAjuda.add(itemSobre);

        barra.add(menuArquivo);
        barra.add(menuConexao);
        barra.add(menuExibir);
        barra.add(menuIdioma);
        barra.add(menuAjuda);
        return barra;
    }

    private JPanel criaAreaLogada()
    {   JPanel area = new JPanel(new BorderLayout());

        // Barra lateral (sidebar)
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.putClientProperty("vetcore.papel", "sidebar");
        sidebar.setPreferredSize(new Dimension(228, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));

        JPanel marca = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        marca.setOpaque(false);
        JLabel logo = new JLabel("VetCore", Icones.carregar("app-20"), JLabel.LEFT);
        logo.putClientProperty("vetcore.tom", "fixo");
        logo.setForeground(Color.WHITE);
        logo.setFont(Tema.fonte(Font.BOLD, 18f));
        logo.setIconTextGap(10);
        marca.add(logo);

        JPanel listaNav = new JPanel();
        listaNav.setOpaque(false);
        listaNav.setLayout(new BoxLayout(listaNav, BoxLayout.Y_AXIS));
        listaNav.setBorder(BorderFactory.createEmptyBorder(16, 0, 12, 0));

        adicionaNav(listaNav, ROTA_PAINEL,       "painel");
        adicionaNav(listaNav, ROTA_AGENDA,       "agenda");
        adicionaNav(listaNav, ROTA_PACIENTES,    "pacientes");
        adicionaNav(listaNav, ROTA_TUTORES,      "tutores");
        adicionaNav(listaNav, ROTA_VETERINARIOS, "veterinarios");
        adicionaNav(listaNav, ROTA_CHAT,         "chat");
        listaNav.add(Box.createVerticalStrut(12));
        adicionaNav(listaNav, ROTA_USUARIOS,     "usuarios");
        adicionaNav(listaNav, ROTA_CONFIG,       "config");
        listaNav.add(Box.createVerticalGlue());

        // Cartao do usuario no rodape da sidebar
        JPanel boxUser = new JPanel(new BorderLayout(0, 8));
        boxUser.setOpaque(false);
        boxUser.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(46, 52, 78)),
                BorderFactory.createEmptyBorder(12, 6, 4, 6)));
        JPanel userInfo = new JPanel(new GridLayout(2, 1, 0, 2));
        userInfo.setOpaque(false);
        usuarioNomeLabel.putClientProperty("vetcore.tom", "fixo");
        usuarioNomeLabel.setForeground(Color.WHITE);
        usuarioNomeLabel.setFont(Tema.fonte(Font.BOLD, 13f));
        usuarioPerfilLabel.putClientProperty("vetcore.tom", "fixo");
        usuarioPerfilLabel.setForeground(new Color(160, 172, 210));
        usuarioPerfilLabel.setFont(Tema.fonte(Font.PLAIN, 11.5f));
        userInfo.add(usuarioNomeLabel);
        userInfo.add(usuarioPerfilLabel);

        botaoLogout.setIcon(Icones.carregar("sair"));
        botaoLogout.addActionListener(e -> fazerLogout(true));
        boxUser.add(userInfo, BorderLayout.CENTER);
        boxUser.add(botaoLogout, BorderLayout.SOUTH);

        sidebar.add(marca, BorderLayout.NORTH);
        sidebar.add(listaNav, BorderLayout.CENTER);
        sidebar.add(boxUser, BorderLayout.SOUTH);

        // Cabecalho da area principal
        JPanel topo = new JPanel(new BorderLayout(12, 0));
        topo.putClientProperty("vetcore.papel", "superficie");
        topo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.borda()),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)));
        tituloPaginaLabel.setFont(Tema.fonte(Font.BOLD, 19f));

        JPanel indicadores = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        indicadores.setOpaque(false);
        onlineLabel.setIcon(Icones.carregar("tutores"));
        onlineLabel.setFont(Tema.fonte(Font.BOLD, 12.5f));
        seguroLabel.setIcon(Icones.carregar("seguranca"));
        seguroLabel.putClientProperty("vetcore.tom", "sucesso");
        seguroLabel.setFont(Tema.fonte(Font.BOLD, 12.5f));
        indicadores.add(onlineLabel);
        indicadores.add(seguroLabel);
        topo.add(tituloPaginaLabel, BorderLayout.WEST);
        topo.add(indicadores, BorderLayout.EAST);

        // Instancia os 8 modulos Swing
        painelInicio       = new PainelInicio(this);
        painelAgenda       = new PainelAgenda(this);
        painelPacientes    = new PainelPacientes(this);
        painelTutores      = new PainelTutores(this);
        painelVeterinarios = new PainelVeterinarios(this);
        painelChat         = new PainelChat(this);
        painelUsuarios     = new PainelUsuarios(this);
        painelConfig       = new PainelConfiguracoes(this);

        registraModulo(ROTA_PAINEL,       painelInicio);
        registraModulo(ROTA_AGENDA,       painelAgenda);
        registraModulo(ROTA_PACIENTES,    painelPacientes);
        registraModulo(ROTA_TUTORES,      painelTutores);
        registraModulo(ROTA_VETERINARIOS, painelVeterinarios);
        registraModulo(ROTA_CHAT,         painelChat);
        registraModulo(ROTA_USUARIOS,     painelUsuarios);
        registraModulo(ROTA_CONFIG,       painelConfig);

        // Rodape / notificacoes em tempo real
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.putClientProperty("vetcore.papel", "superficie");
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.borda()),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        notificacaoLabel.setFont(Tema.fonte(Font.PLAIN, 12.5f));
        rodape.add(notificacaoLabel, BorderLayout.WEST);

        JPanel centro = new JPanel(new BorderLayout());
        centro.add(topo, BorderLayout.NORTH);
        centro.add(moduloPanel, BorderLayout.CENTER);
        centro.add(rodape, BorderLayout.SOUTH);

        area.add(sidebar, BorderLayout.WEST);
        area.add(centro, BorderLayout.CENTER);
        return area;
    }

    private void adicionaNav(JPanel pai, String rota, String icone)
    {   JButton b = new JButton();
        b.putClientProperty("vetcore.tipo", "nav");
        b.setIcon(Icones.carregar(icone));
        b.setIconTextGap(10);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        b.addActionListener(e -> navegar(rota));
        botoesNav.put(rota, b);
        pai.add(b);
        pai.add(Box.createVerticalStrut(4));
    }

    private void registraModulo(String rota, PainelModulo m)
    {   modulos.put(rota, m);
        moduloPanel.add((Component) m, rota);
    }

    // =====================================================================
    //  Ciclo de sessao e navegacao
    // =====================================================================

    public void conectarAutomatico()
    {   painelLogin.conectar(false);
    }

    public void aoLogar(Map<String, Object> respostaLogin)
    {   this.dadosSessao = respostaLogin;
        this.usuarioAtual = DadosMapa.mapa(respostaLogin.get("usuario"));
        this.logado = true;

        usuarioNomeLabel.setText(DadosMapa.str(usuarioAtual, "nome"));
        usuarioPerfilLabel.setText(IdiomaCliente.get("perfil." + getPerfil()));
        botoesNav.get(ROTA_USUARIOS).setVisible(ehAdmin());
        itemLogout.setEnabled(true);

        raizCards.show(raizPanel, "app");
        navegar(ROTA_PAINEL);

        if (DadosMapa.bool(respostaLogin, "senhaExpirada"))
        {   int dias = DadosMapa.inteiro(respostaLogin, "diasDesdeTrocaSenha");
            notificar(IdiomaCliente.get("painel.senhaAntiga", dias), true);
        }
        executar("online.listar", Map.of(), r ->
        {   if (r.isOk())
                atualizaOnline(DadosMapa.listaMapas(r.getDados()));
        });
    }

    public void fazerLogout(boolean confirmar)
    {   if (!logado)
            return;
        if (confirmar && JOptionPane.showConfirmDialog(this, IdiomaCliente.get("sair.texto"),
                IdiomaCliente.get("sair.titulo"), JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        if (conexao.estaConectado())
            executar("sessao.logout", Map.of(), r -> { });
        logado = false;
        dadosSessao = Map.of();
        usuarioAtual = Map.of();
        itemLogout.setEnabled(false);
        raizCards.show(raizPanel, "login");
        painelLogin.limparCamposAoSair();
    }

    public void navegar(String rota)
    {   if (ROTA_USUARIOS.equals(rota) && !ehAdmin())
            rota = ROTA_PAINEL;
        rotaAtual = rota;
        moduloCards.show(moduloPanel, rota);
        for (Map.Entry<String, JButton> e : botoesNav.entrySet())
        {   e.getValue().putClientProperty("vetcore.ativo", e.getKey().equals(rota));
            Tema.estilizaBotao(e.getValue());
        }
        atualizaTituloPagina();
        PainelModulo m = modulos.get(rota);
        if (m != null && logado)
            m.recarregar();
    }

    public void recarregarAtual()
    {   if (!logado)
            return;
        PainelModulo m = modulos.get(rotaAtual);
        if (m != null)
            m.recarregar();
    }

    public void abrirNovaConsulta(Integer animalIdPreSelecionado)
    {   DialogoNovaConsulta dlg = new DialogoNovaConsulta(this, null, animalIdPreSelecionado);
        if (dlg.mostrar())
            recarregarAtual();
    }

    public void abrirAtendimento(int consultaId)
    {   DialogoAtendimento dlg = new DialogoAtendimento(this, consultaId);
        dlg.mostrar();
        recarregarAtual();
    }

    // =====================================================================
    //  Rede, eventos em tempo real e exportacao
    // =====================================================================

    /** Executa um comando no servidor em background (SwingWorker) sem travar a EDT. */
    public void executar(String comando, Map<String, String> params, Consumer<Mensagem> aoTerminar)
    {   setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Mensagem, Void>()
        {   @Override
            protected Mensagem doInBackground()
            {   return conexao.requisitar(comando, params);
            }

            @Override
            protected void done()
            {   setCursor(Cursor.getDefaultCursor());
                try
                {   Mensagem r = get();
                    if (!r.isOk() && "erro.naoLogado".equals(r.getErro()) && logado)
                    {   JOptionPane.showMessageDialog(TelaPrincipalCliente.this, IdiomaCliente.get("erro.naoLogado"),
                                IdiomaCliente.get("comum.erro"), JOptionPane.WARNING_MESSAGE);
                        fazerLogout(false);
                        return;
                    }
                    if (aoTerminar != null)
                        aoTerminar.accept(r);
                }
                catch (Exception e)
                {   if (aoTerminar != null)
                        aoTerminar.accept(Mensagem.erro(0, "erro.interno"));
                }
            }
        }.execute();
    }

    /** Solicita relatorio traduzido no servidor e grava o .txt em Documentos/VetCore. */
    public void exportarRelatorio(String tipo, Map<String, String> extras)
    {   Map<String, String> p = new LinkedHashMap<>();
        p.put("tipo", tipo);
        p.put("idioma", IdiomaCliente.getIdioma().toString());
        if (extras != null)
            p.putAll(extras);
        executar("relatorios.gerar", p, r ->
        {   if (!r.isOk())
            {   erroDialogo(r.getErro());
                return;
            }
            try
            {   Map<String, Object> d = DadosMapa.mapa(r.getDados());
                File f = Exportador.gravar(DadosMapa.str(d, "nomeArquivo"), (List<?>) d.get("linhas"));
                notificar(IdiomaCliente.get("exportar.ok", f.getName()), false);
                Object[] opcoes = { IdiomaCliente.get("comum.ok"), IdiomaCliente.get("config.abrirPasta") };
                int op = JOptionPane.showOptionDialog(this,
                        IdiomaCliente.get("exportar.ok", f.getName()) + "\n" + f.getAbsolutePath(),
                        IdiomaCliente.get("exportar.titulo"), JOptionPane.DEFAULT_OPTION,
                        JOptionPane.INFORMATION_MESSAGE, Icones.carregar("exportar"), opcoes, opcoes[0]);
                if (op == 1)
                    Exportador.abrirPasta();
            }
            catch (IOException | ClassCastException e)
            {   JOptionPane.showMessageDialog(this, IdiomaCliente.get("erro.exportar") + ": " + e.getMessage(),
                        IdiomaCliente.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void aoEventoServidor(Mensagem m)
    {   String ev = m.getComando();
        if (Protocolo.EV_AVISO.equals(ev))
        {   Map<String, Object> d = DadosMapa.mapa(m.getDados());
            String txt = DadosMapa.str(d, "texto");
            notificar(IdiomaCliente.get("evento.avisoServidor") + ": " + txt, true);
            JOptionPane.showMessageDialog(this, txt, IdiomaCliente.get("evento.avisoServidor"),
                    JOptionPane.INFORMATION_MESSAGE, Icones.carregar("aviso"));
        }
        else if (Protocolo.EV_CHAT.equals(ev))
        {   Map<String, Object> d = DadosMapa.mapa(m.getDados());
            painelChat.receberMensagem(d);
            if (logado && !ROTA_CHAT.equals(rotaAtual))
                notificar(DadosMapa.str(d, "nome") + ": " + DadosMapa.str(d, "texto"), false);
        }
        else if (Protocolo.EV_PRESENCA.equals(ev))
            atualizaOnline(DadosMapa.listaMapas(m.getDados()));
        else if (Protocolo.EV_DADOS.equals(ev))
        {   Map<String, Object> d = DadosMapa.mapa(m.getDados());
            int porId = DadosMapa.inteiro(d, "porId");
            if (logado && porId != getUsuarioId())
            {   String msg = IdiomaCliente.get("evento.dados." + DadosMapa.str(d, "acao"),
                        DadosMapa.str(d, "por"),
                        IdiomaCliente.get("entidade." + DadosMapa.str(d, "entidade")),
                        DadosMapa.str(d, "descricao"));
                notificar(msg, false);
                recarregarAtual();
            }
        }
        else if (Protocolo.EV_DESCONECTAR.equals(ev))
        {   notificar(IdiomaCliente.get("desconectado.titulo"), true);
        }
    }

    private void aoMudarConexao()
    {   boolean ok = conexao.estaConectado();
        painelLogin.atualizaEstadoConexao();
        itemDesconectar.setEnabled(ok);
        seguroLabel.setText(ok ? IdiomaCliente.get("topo.seguro") : IdiomaCliente.get("launcher.status.desconectado"));
        if (!ok && logado)
        {   int op = JOptionPane.showConfirmDialog(this,
                    IdiomaCliente.get("desconectado.texto", conexao.getHost() + ":" + conexao.getPorta())
                    + "\n\n" + IdiomaCliente.get("desconectado.reconectar") + "?",
                    IdiomaCliente.get("desconectado.titulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (op == JOptionPane.YES_OPTION)
                reconectar();
            else
                fazerLogout(false);
        }
    }

    private void reconectar()
    {   if (logado)
            fazerLogout(false);
        painelLogin.conectar(false);
    }

    private void atualizaOnline(List<Map<String, Object>> lista)
    {   this.usuariosOnline = lista;
        onlineLabel.setText(IdiomaCliente.get("online.contagem", lista.size()));
        painelInicio.atualizaOnline(lista);
        painelChat.atualizaOnline(lista);
    }

    // =====================================================================
    //  Idioma, Tema e Utilitarios
    // =====================================================================

    public void trocarIdioma(Locale l)
    {   prefs.set("idioma", l.toString());
        IdiomaCliente.setIdioma(l);
    }

    public void alternarTema()
    {   Tema.setEscuro(!Tema.isEscuro());
        prefs.set("tema", Tema.nome());
    }

    private void aplicaIdioma()
    {   setTitle(IdiomaCliente.get("launcher.titulo"));
        menuArquivo.setText(IdiomaCliente.get("launcher.menu.arquivo"));
        menuConexao.setText(IdiomaCliente.get("launcher.menu.conexao"));
        menuExibir.setText(IdiomaCliente.get("menu.exibir"));
        menuIdioma.setText(IdiomaCliente.get("launcher.idioma"));
        menuAjuda.setText(IdiomaCliente.get("launcher.menu.ajuda"));

        itemPasta.setText(IdiomaCliente.get("launcher.menu.pasta"));
        itemLogout.setText(IdiomaCliente.get("menu.sessao.sair"));
        itemLogout.setEnabled(logado);
        itemSair.setText(IdiomaCliente.get("launcher.sair"));
        itemReconectar.setText(IdiomaCliente.get("login.conectar"));
        itemDesconectar.setText(IdiomaCliente.get("launcher.menu.desconectar"));
        itemDesconectar.setEnabled(conexao.estaConectado());
        itemAtualizar.setText(IdiomaCliente.get("comum.atualizar"));
        itemTema.setText(IdiomaCliente.get("menu.tema"));
        itemSobre.setText(IdiomaCliente.get("launcher.menu.sobre"));

        for (int i = 0; i < itensIdioma.length; i++)
            itensIdioma[i].setSelected(IdiomaCliente.SUPORTADOS[i].equals(IdiomaCliente.getIdioma()));

        botoesNav.get(ROTA_PAINEL).setText(IdiomaCliente.get("nav.painel"));
        botoesNav.get(ROTA_AGENDA).setText(IdiomaCliente.get("nav.agenda"));
        botoesNav.get(ROTA_PACIENTES).setText(IdiomaCliente.get("nav.pacientes"));
        botoesNav.get(ROTA_TUTORES).setText(IdiomaCliente.get("nav.tutores"));
        botoesNav.get(ROTA_VETERINARIOS).setText(IdiomaCliente.get("nav.veterinarios"));
        botoesNav.get(ROTA_CHAT).setText(IdiomaCliente.get("nav.equipe"));
        botoesNav.get(ROTA_USUARIOS).setText(IdiomaCliente.get("nav.usuarios"));
        botoesNav.get(ROTA_CONFIG).setText(IdiomaCliente.get("nav.configuracoes"));
        botaoLogout.setText(IdiomaCliente.get("sair.confirmar"));

        onlineLabel.setText(IdiomaCliente.get("online.contagem", usuariosOnline.size()));
        seguroLabel.setText(conexao.estaConectado() ? IdiomaCliente.get("topo.seguro")
                                                    : IdiomaCliente.get("launcher.status.desconectado"));
        if (logado)
            usuarioPerfilLabel.setText(IdiomaCliente.get("perfil." + getPerfil()));
        atualizaTituloPagina();
        painelLogin.aplicaIdioma();
        for (PainelModulo m : modulos.values())
            m.aplicaIdioma();
    }

    private void atualizaTituloPagina()
    {   String chave = ROTA_CHAT.equals(rotaAtual) ? "nav.equipe" : "nav." + rotaAtual;
        tituloPaginaLabel.setText(IdiomaCliente.get(chave));
    }

    private void aplicaTema()
    {   Tema.aplicarNaArvore(getContentPane());
        painelLogin.aplicaIdioma();
        for (PainelModulo m : modulos.values())
            m.aplicaTema();
        for (Map.Entry<String, JButton> e : botoesNav.entrySet())
            Tema.estilizaBotao(e.getValue());
        repaint();
    }

    public void notificar(String texto, boolean alerta)
    {   notificacaoLabel.setIcon(Icones.carregar(alerta ? "aviso" : "seguranca"));
        notificacaoLabel.setForeground(alerta ? Tema.aviso() : Tema.textoSuave());
        notificacaoLabel.setText(texto);
    }

    public void erroDialogo(String codigoErro)
    {   JOptionPane.showMessageDialog(this, IdiomaCliente.erro(codigoErro),
                IdiomaCliente.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
    }

    private void sair()
    {   if (JOptionPane.showConfirmDialog(this, IdiomaCliente.get("launcher.confirmaSair"),
                itemSair.getText(), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
        {   conexao.desconectar();
            System.exit(0);
        }
    }

    // =====================================================================
    //  Getters de contexto
    // =====================================================================

    public ConexaoServidor getConexao()             { return conexao; }
    public Preferencias getPrefs()                  { return prefs; }
    public Map<String, Object> getDadosSessao()     { return dadosSessao; }
    public Map<String, Object> getUsuario()         { return usuarioAtual; }
    public int getUsuarioId()                       { return DadosMapa.inteiro(usuarioAtual, "id"); }
    public String getPerfil()                       { return DadosMapa.str(usuarioAtual, "perfil"); }
    public boolean ehAdmin()                        { return "ADMIN".equals(getPerfil()); }
    public boolean ehVet()                          { return "VETERINARIO".equals(getPerfil()); }
    public boolean ehRecepcao()                     { return "RECEPCAO".equals(getPerfil()); }
    public List<Map<String, Object>> getOnline()    { return usuariosOnline; }
}

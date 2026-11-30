package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

/**
 * Painel inicial (Dashboard) em Swing puro:
 *  - saudacao, ultimo acesso e atalhos rapidos;
 *  - 4 cartoes de indicadores (KPIs);
 *  - 2 graficos 2D desenhados com Graphics2D (proximos 7 dias e pacientes por especie);
 *  - tabela de proximas consultas (duplo clique abre atendimento), aniversariantes e equipe online.
 */
public class PainelInicio extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JLabel saudacaoLabel = new JLabel();
    private final JLabel ultimoAcessoLabel = new JLabel();
    private final JButton novaConsultaBtn = Tema.botaoPrimario("");
    private final JButton abrirChatBtn = Tema.botaoSecundario("");

    private final JLabel kpiHojeTit = new JLabel(), kpiHojeVal = new JLabel("0"), kpiHojeSub = new JLabel(" ");
    private final JLabel kpiSemTit  = new JLabel(), kpiSemVal  = new JLabel("0"), kpiSemSub  = new JLabel(" ");
    private final JLabel kpiPacTit  = new JLabel(), kpiPacVal  = new JLabel("0"), kpiPacSub  = new JLabel(" ");
    private final JLabel kpiTutTit  = new JLabel(), kpiTutVal  = new JLabel("0"), kpiTutSub  = new JLabel(" ");

    private final GraficoBarras graficoSemana = new GraficoBarras(Tema.primario());
    private final GraficoBarras graficoEspecies = new GraficoBarras(Tema.roxo());

    private final JLabel proxTit = new JLabel();
    private final ModeloProximas modeloProx = new ModeloProximas();
    private final JTable tabelaProx = new JTable(modeloProx);

    private final JLabel anivTit = new JLabel();
    private final DefaultListModel<String> modeloAniv = new DefaultListModel<>();
    private final JList<String> listaAniv = new JList<>(modeloAniv);

    private final JLabel onlineTit = new JLabel();
    private final DefaultListModel<String> modeloOnline = new DefaultListModel<>();
    private final JList<String> listaOnline = new JList<>(modeloOnline);

    private Map<String, Object> ultimoResumo = Map.of();

    public PainelInicio(TelaPrincipalCliente app)
    {   this.app = app;
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Topo: saudacao + botoes rapidos
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
        textos.setOpaque(false);
        saudacaoLabel.setFont(Tema.fonte(Font.BOLD, 20f));
        ultimoAcessoLabel.putClientProperty("vetcore.tom", "suave");
        ultimoAcessoLabel.setFont(Tema.fonte(Font.PLAIN, 12.5f));
        textos.add(saudacaoLabel);
        textos.add(ultimoAcessoLabel);

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acoes.setOpaque(false);
        novaConsultaBtn.setIcon(Icones.carregar("adicionar"));
        novaConsultaBtn.addActionListener(e -> app.abrirNovaConsulta(null));
        abrirChatBtn.setIcon(Icones.carregar("chat"));
        abrirChatBtn.addActionListener(e -> app.navegar(TelaPrincipalCliente.ROTA_CHAT));
        acoes.add(abrirChatBtn);
        acoes.add(novaConsultaBtn);

        topo.add(textos, BorderLayout.WEST);
        topo.add(acoes, BorderLayout.EAST);

        // Linha de 4 KPIs
        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(cartaoKpi(kpiHojeTit, kpiHojeVal, kpiHojeSub, "agenda"));
        kpis.add(cartaoKpi(kpiSemTit,  kpiSemVal,  kpiSemSub,  "servidor"));
        kpis.add(cartaoKpi(kpiPacTit,  kpiPacVal,  kpiPacSub,  "pacientes"));
        kpis.add(cartaoKpi(kpiTutTit,  kpiTutVal,  kpiTutSub,  "tutores"));

        // Meio: 2 graficos 2D
        JPanel graficos = new JPanel(new GridLayout(1, 2, 12, 0));
        graficos.setOpaque(false);
        graficos.setPreferredSize(new Dimension(0, 210));
        graficoSemana.setPreferredSize(new Dimension(320, 200));
        graficoEspecies.setPreferredSize(new Dimension(320, 200));
        graficos.add(graficoSemana);
        graficos.add(graficoEspecies);

        // Inferior: proximas consultas + (aniversariantes / online)
        JPanel cardProx = Tema.cartao(null);
        cardProx.setLayout(new BorderLayout(0, 8));
        proxTit.setFont(Tema.fonte(Font.BOLD, 14f));
        proxTit.setIcon(Icones.carregar("agenda"));
        Tema.estilizaTabela(tabelaProx);
        tabelaProx.addMouseListener(new MouseAdapter()
        {   @Override
            public void mouseClicked(MouseEvent e)
            {   if (e.getClickCount() == 2 && tabelaProx.getSelectedRow() >= 0)
                {   Map<String, Object> c = modeloProx.get(tabelaProx.getSelectedRow());
                    app.abrirAtendimento(DadosMapa.inteiro(c, "id"));
                }
            }
        });
        cardProx.add(proxTit, BorderLayout.NORTH);
        cardProx.add(new JScrollPane(tabelaProx), BorderLayout.CENTER);

        JPanel lateralDir = new JPanel(new GridLayout(2, 1, 0, 12));
        lateralDir.setOpaque(false);
        lateralDir.setPreferredSize(new Dimension(280, 0));

        JPanel cardAniv = Tema.cartao(null);
        cardAniv.setLayout(new BorderLayout(0, 6));
        anivTit.setFont(Tema.fonte(Font.BOLD, 13.5f));
        anivTit.setIcon(Icones.carregar("pacientes"));
        cardAniv.add(anivTit, BorderLayout.NORTH);
        cardAniv.add(new JScrollPane(listaAniv), BorderLayout.CENTER);

        JPanel cardOnline = Tema.cartao(null);
        cardOnline.setLayout(new BorderLayout(0, 6));
        onlineTit.setFont(Tema.fonte(Font.BOLD, 13.5f));
        onlineTit.setIcon(Icones.carregar("tutores"));
        cardOnline.add(onlineTit, BorderLayout.NORTH);
        cardOnline.add(new JScrollPane(listaOnline), BorderLayout.CENTER);

        lateralDir.add(cardAniv);
        lateralDir.add(cardOnline);

        JPanel inferior = new JPanel(new BorderLayout(12, 0));
        inferior.setOpaque(false);
        inferior.add(cardProx, BorderLayout.CENTER);
        inferior.add(lateralDir, BorderLayout.EAST);

        JPanel blocoSuperior = new JPanel(new BorderLayout(0, 12));
        blocoSuperior.setOpaque(false);
        blocoSuperior.add(topo, BorderLayout.NORTH);
        blocoSuperior.add(kpis, BorderLayout.CENTER);
        blocoSuperior.add(graficos, BorderLayout.SOUTH);

        add(blocoSuperior, BorderLayout.NORTH);
        add(inferior, BorderLayout.CENTER);
        aplicaIdioma();
    }

    private JPanel cartaoKpi(JLabel tit, JLabel val, JLabel sub, String icone)
    {   JPanel c = Tema.cartao(null);
        c.setLayout(new BorderLayout(0, 6));
        tit.setIcon(Icones.carregar(icone));
        tit.setIconTextGap(8);
        tit.putClientProperty("vetcore.tom", "suave");
        tit.setFont(Tema.fonte(Font.BOLD, 12f));
        val.setFont(Tema.fonte(Font.BOLD, 28f));
        sub.putClientProperty("vetcore.tom", "suave");
        sub.setFont(Tema.fonte(Font.PLAIN, 11.5f));
        c.add(tit, BorderLayout.NORTH);
        c.add(val, BorderLayout.CENTER);
        c.add(sub, BorderLayout.SOUTH);
        return c;
    }

    @Override
    public void recarregar()
    {   app.executar("painel.resumo", Map.of(), r ->
        {   if (!r.isOk())
                return;
            ultimoResumo = DadosMapa.mapa(r.getDados());
            preencheResumo();
        });
    }

    private void preencheResumo()
    {   int hora = LocalTime.now().getHour();
        String saud = hora < 12 ? IdiomaCliente.get("painel.bomDia")
                    : hora < 18 ? IdiomaCliente.get("painel.boaTarde")
                    : IdiomaCliente.get("painel.boaNoite");
        saudacaoLabel.setText(saud + ", " + DadosMapa.str(app.getUsuario(), "nome") + "!");

        String ult = DadosMapa.str(app.getDadosSessao(), "acessoAnterior");
        ultimoAcessoLabel.setText(ult.isEmpty() ? IdiomaCliente.get("painel.primeiroAcesso")
                                                : IdiomaCliente.get("painel.ultimoAcesso", IdiomaCliente.dataHora(ult)));

        kpiHojeVal.setText(String.valueOf(DadosMapa.inteiro(ultimoResumo, "consultasHoje")));
        kpiHojeSub.setText(IdiomaCliente.get("painel.kpi.pendentes", DadosMapa.inteiro(ultimoResumo, "pendentesHoje")));
        kpiSemVal.setText(String.valueOf(DadosMapa.inteiro(ultimoResumo, "proximos7")));
        kpiSemSub.setText(IdiomaCliente.get("painel.kpi.canceladas", DadosMapa.inteiro(ultimoResumo, "canceladas30")));
        kpiPacVal.setText(String.valueOf(DadosMapa.inteiro(ultimoResumo, "animais")));
        kpiPacSub.setText(IdiomaCliente.get("painel.kpi.realizadasMes", DadosMapa.inteiro(ultimoResumo, "realizadasMes")));
        kpiTutVal.setText(String.valueOf(DadosMapa.inteiro(ultimoResumo, "tutores")));
        kpiTutSub.setText(IdiomaCliente.get("painel.kpi.veterinarios", DadosMapa.inteiro(ultimoResumo, "veterinarios")));

        List<String> rotSem = new ArrayList<>();
        List<Integer> valSem = new ArrayList<>();
        for (Map<String, Object> d : DadosMapa.listaMapas(ultimoResumo.get("semana")))
        {   String dt = DadosMapa.str(d, "data");
            rotSem.add(dt.length() >= 10 ? dt.substring(8, 10) + "/" + dt.substring(5, 7) : dt);
            valSem.add(DadosMapa.inteiro(d, "total"));
        }
        graficoSemana.setDados(IdiomaCliente.get("painel.graficoSemana"), rotSem, valSem);

        List<String> rotEsp = new ArrayList<>();
        List<Integer> valEsp = new ArrayList<>();
        for (Map<String, Object> e : DadosMapa.listaMapas(ultimoResumo.get("especies")))
        {   String esp = DadosMapa.str(e, "especie");
            String trad = IdiomaCliente.get("especie." + esp);
            rotEsp.add(trad.startsWith("especie.") ? esp : trad);
            valEsp.add(DadosMapa.inteiro(e, "total"));
        }
        graficoEspecies.setDados(IdiomaCliente.get("painel.graficoEspecies"), rotEsp, valEsp);

        modeloProx.atualiza(DadosMapa.listaMapas(ultimoResumo.get("proximas")));

        modeloAniv.clear();
        List<Map<String, Object>> anivs = DadosMapa.listaMapas(ultimoResumo.get("aniversariantes"));
        if (anivs.isEmpty())
            modeloAniv.addElement(IdiomaCliente.get("painel.semAniversariantes"));
        else
            for (Map<String, Object> a : anivs)
            {   int dias = DadosMapa.inteiro(a, "diasAteAniversario");
                String quando = dias == 0 ? IdiomaCliente.get("painel.hoje") : IdiomaCliente.get("painel.emDias", dias);
                modeloAniv.addElement(DadosMapa.str(a, "nome") + " (" + DadosMapa.str(a, "tutorNome") + ") — " + quando);
            }
        atualizaOnline(DadosMapa.listaMapas(ultimoResumo.get("online")));
    }

    public void atualizaOnline(List<Map<String, Object>> lista)
    {   modeloOnline.clear();
        for (Map<String, Object> u : lista)
            modeloOnline.addElement("● " + DadosMapa.str(u, "nome") + " (" + IdiomaCliente.get("perfil." + DadosMapa.str(u, "perfil")) + ")");
    }

    @Override
    public void aplicaIdioma()
    {   novaConsultaBtn.setText(IdiomaCliente.get("agenda.nova"));
        abrirChatBtn.setText(IdiomaCliente.get("painel.abrirChat"));
        kpiHojeTit.setText(IdiomaCliente.get("painel.kpi.hoje"));
        kpiSemTit.setText(IdiomaCliente.get("painel.kpi.semana"));
        kpiPacTit.setText(IdiomaCliente.get("painel.kpi.pacientes"));
        kpiTutTit.setText(IdiomaCliente.get("painel.kpi.tutores"));
        proxTit.setText(IdiomaCliente.get("painel.proximas"));
        anivTit.setText(IdiomaCliente.get("painel.aniversariantes"));
        onlineTit.setText(IdiomaCliente.get("painel.equipeOnline"));
        modeloProx.fireTableStructureChanged();
        if (!ultimoResumo.isEmpty())
            preencheResumo();
    }

    @Override
    public void aplicaTema()
    {   graficoSemana.repaint();
        graficoEspecies.repaint();
    }

    // ---------------- Tabela de proximas consultas ----------------
    private static class ModeloProximas extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = List.of();

        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 4; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] { "agenda.data", "agenda.paciente", "pacientes.tutor", "agenda.veterinario" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return IdiomaCliente.dataHora(DadosMapa.str(m, "dataHora"));
                case 1: return DadosMapa.str(m, "animalNome");
                case 2: return DadosMapa.str(m, "tutorNome");
                default: return DadosMapa.str(m, "vetNome");
            }
        }
    }

    // ---------------- Grafico de barras 2D (Java2D puro) ----------------
    private static class GraficoBarras extends JPanel
    {   private static final long serialVersionUID = 1L;
        private final Color corBarra;
        private String titulo = "";
        private List<String> rotulos = List.of();
        private List<Integer> valores = List.of();

        GraficoBarras(Color corBarra)
        {   this.corBarra = corBarra;
            putClientProperty("vetcore.cartao", Boolean.TRUE);
        }

        void setDados(String titulo, List<String> rotulos, List<Integer> valores)
        {   this.titulo = titulo;
            this.rotulos = rotulos;
            this.valores = valores;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0)
        {   super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(Tema.texto());
            g.setFont(Tema.fonte(Font.BOLD, 13f));
            g.drawString(titulo, 16, 26);

            if (valores.isEmpty())
            {   g.dispose();
                return;
            }
            int max = 1;
            for (int v : valores)
                if (v > max) max = v;

            int padEsq = 18, padDir = 18, padTopo = 46, padBase = 30;
            int areaW = Math.max(40, w - padEsq - padDir);
            int areaH = Math.max(40, h - padTopo - padBase);
            int n = valores.size();
            int passo = areaW / Math.max(1, n);
            int larg = Math.max(14, Math.min(44, passo - 14));

            g.setColor(Tema.borda());
            g.drawLine(padEsq, padTopo + areaH, w - padDir, padTopo + areaH);

            g.setFont(Tema.fonte(Font.PLAIN, 11f));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < n; i++)
            {   int v = valores.get(i);
                int alt = (int) Math.round((v / (double) max) * (areaH - 14));
                int x = padEsq + i * passo + (passo - larg) / 2;
                int y = padTopo + areaH - alt;

                g.setColor(corBarra);
                g.fillRoundRect(x, y, larg, Math.max(2, alt), 6, 6);

                String vs = String.valueOf(v);
                g.setColor(Tema.texto());
                g.drawString(vs, x + (larg - fm.stringWidth(vs)) / 2, y - 4);

                String rot = rotulos.get(i);
                if (rot.length() > 9)
                    rot = rot.substring(0, 8) + ".";
                g.setColor(Tema.textoSuave());
                g.drawString(rot, x + (larg - fm.stringWidth(rot)) / 2, padTopo + areaH + 16);
            }
            g.dispose();
        }
    }
}

package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/**
 * Modulo de Pacientes (Animais) em Swing:
 *  - JTable com filtro por especie (JComboBox) e busca textual;
 *  - CRUD completo em JDialog modal;
 *  - Prontuario completo com linha do tempo de consultas e exportacao .txt.
 */
public class PainelPacientes extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;
    private static final String[] ESPECIES = { "Cachorro", "Gato", "Coelho", "Ave", "Hamster", "Réptil", "Peixe", "Outro" };

    private final TelaPrincipalCliente app;

    private final JTextField buscaField = new JTextField(18);
    private final JComboBox<String> especieCombo = new JComboBox<>();
    private final JButton buscarBtn = Tema.botaoSecundario("");
    private final JButton novoBtn = Tema.botaoPrimario("");
    private final JButton prontuarioBtn = Tema.botaoSecundario("");
    private final JButton editarBtn = Tema.botaoSecundario("");
    private final JButton excluirBtn = Tema.botaoPerigo("");
    private final JLabel totalLabel = new JLabel();

    private final ModeloPacientes modelo = new ModeloPacientes();
    private final JTable tabela = new JTable(modelo);

    public PainelPacientes(TelaPrincipalCliente app)
    {   this.app = app;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel barra = Tema.cartao(null);
        barra.setLayout(new BorderLayout(8, 8));

        JPanel esq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        esq.setOpaque(false);
        buscarBtn.setIcon(Icones.carregar("buscar"));
        buscarBtn.addActionListener(e -> recarregar());
        buscaField.addActionListener(e -> recarregar());
        especieCombo.addActionListener(e ->
        {   if (isShowing())
                recarregar();
        });
        esq.add(buscaField);
        esq.add(especieCombo);
        esq.add(buscarBtn);

        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        dir.setOpaque(false);
        novoBtn.setIcon(Icones.carregar("adicionar"));
        prontuarioBtn.setIcon(Icones.carregar("auditoria"));
        editarBtn.setIcon(Icones.carregar("editar"));
        excluirBtn.setIcon(Icones.carregar("excluir"));

        novoBtn.addActionListener(e -> abrirFormulario(null));
        prontuarioBtn.addActionListener(e -> abrirProntuario());
        editarBtn.addActionListener(e -> { Map<String, Object> a = selecionado(); if (a != null) abrirFormulario(a); });
        excluirBtn.addActionListener(e -> excluirSelecionado());

        dir.add(novoBtn);
        dir.add(prontuarioBtn);
        dir.add(editarBtn);
        dir.add(excluirBtn);

        totalLabel.putClientProperty("vetcore.tom", "suave");
        barra.add(esq, BorderLayout.WEST);
        barra.add(dir, BorderLayout.EAST);
        barra.add(totalLabel, BorderLayout.SOUTH);

        Tema.estilizaTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);
        tabela.addMouseListener(new MouseAdapter()
        {   @Override
            public void mouseClicked(MouseEvent e)
            {   if (e.getClickCount() == 2)
                    abrirProntuario();
            }
        });

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        aplicaIdioma();
    }

    @Override
    public void recarregar()
    {   int idx = especieCombo.getSelectedIndex();
        String esp = idx > 0 && idx <= ESPECIES.length ? ESPECIES[idx - 1] : "";
        app.executar("animais.listar", DadosMapa.params("busca", buscaField.getText().trim(), "especie", esp), r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                return;
            }
            List<Map<String, Object>> lista = DadosMapa.listaMapas(r.getDados());
            modelo.atualiza(lista);
            totalLabel.setText(IdiomaCliente.get("pacientes.subtitulo", lista.size()));
        });
    }

    private Map<String, Object> selecionado()
    {   int row = tabela.getSelectedRow();
        return row < 0 ? null : modelo.get(tabela.convertRowIndexToModel(row));
    }

    private void abrirFormulario(Map<String, Object> existente)
    {   app.executar("tutores.listar", Map.of(), rt ->
        {   if (!rt.isOk())
            {   app.erroDialogo(rt.getErro());
                return;
            }
            List<Map<String, Object>> tutores = DadosMapa.listaMapas(rt.getDados());
            JDialog dlg = new JDialog(app, IdiomaCliente.get(existente == null ? "pacientes.novo" : "pacientes.editar"), true);

            JTextField nomeF = new JTextField(DadosMapa.str(existente, "nome"), 22);
            JComboBox<String> espF = new JComboBox<>(ESPECIES);
            if (existente != null)
                espF.setSelectedItem(DadosMapa.str(existente, "especie"));
            JTextField racaF = new JTextField(DadosMapa.str(existente, "raca"), 22);
            JTextField pesoF = new JTextField(existente == null ? "" : String.valueOf(DadosMapa.real(existente, "peso")), 10);
            JTextField nascF = new JTextField(DadosMapa.str(existente, "dataNascimento"), 12);
            JComboBox<PainelAgenda.ItemCombo> tutorF = new JComboBox<>();
            int tutorAlvo = existente == null ? 0 : DadosMapa.inteiro(existente, "tutorId");
            for (Map<String, Object> t : tutores)
            {   PainelAgenda.ItemCombo ic = new PainelAgenda.ItemCombo(DadosMapa.inteiro(t, "id"), DadosMapa.str(t, "nome"));
                tutorF.addItem(ic);
                if (ic.id == tutorAlvo)
                    tutorF.setSelectedItem(ic);
            }

            JPanel form = new JPanel(new GridBagLayout());
            form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(5, 5, 5, 5);
            g.fill = GridBagConstraints.HORIZONTAL;
            Object[][] linhas =
            {   { IdiomaCliente.get("pacientes.nome") + ":", nomeF },
                { IdiomaCliente.get("pacientes.especie") + ":", espF },
                { IdiomaCliente.get("pacientes.raca") + ":", racaF },
                { IdiomaCliente.get("pacientes.peso") + ":", pesoF },
                { IdiomaCliente.get("pacientes.nascimento") + " (AAAA-MM-DD):", nascF },
                { IdiomaCliente.get("pacientes.tutor") + ":", tutorF }
            };
            for (int i = 0; i < linhas.length; i++)
            {   g.gridx = 0; g.gridy = i; g.weightx = 0; form.add(new JLabel((String) linhas[i][0]), g);
                g.gridx = 1; g.weightx = 1; form.add((java.awt.Component) linhas[i][1], g);
            }

            JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            JButton canc = Tema.botaoSecundario(IdiomaCliente.get("comum.cancelar"));
            JButton salv = Tema.botaoPrimario(IdiomaCliente.get("comum.salvar"));
            canc.addActionListener(ev -> dlg.dispose());
            salv.addActionListener(ev ->
            {   PainelAgenda.ItemCombo tut = (PainelAgenda.ItemCombo) tutorF.getSelectedItem();
                if (tut == null)
                    return;
                Map<String, String> p = DadosMapa.params(
                        "id", existente == null ? "" : DadosMapa.inteiro(existente, "id"),
                        "nome", nomeF.getText().trim(),
                        "especie", String.valueOf(espF.getSelectedItem()),
                        "raca", racaF.getText().trim(),
                        "peso", pesoF.getText().trim(),
                        "dataNascimento", nascF.getText().trim(),
                        "tutorId", tut.id);
                app.executar("animais.salvar", p, r ->
                {   if (!r.isOk())
                        app.erroDialogo(r.getErro());
                    else
                    {   dlg.dispose();
                        app.notificar(IdiomaCliente.get(existente == null ? "pacientes.cadastrado" : "pacientes.atualizado",
                                nomeF.getText().trim()), false);
                        recarregar();
                    }
                });
            });
            botoes.add(canc);
            botoes.add(salv);

            JPanel raiz = new JPanel(new BorderLayout());
            raiz.add(form, BorderLayout.CENTER);
            raiz.add(botoes, BorderLayout.SOUTH);
            dlg.setContentPane(raiz);
            Tema.aplicarNaArvore(dlg.getContentPane());
            dlg.pack();
            dlg.setLocationRelativeTo(app);
            dlg.setVisible(true);
        });
    }

    private void abrirProntuario()
    {   Map<String, Object> a = selecionado();
        if (a == null)
            return;
        int id = DadosMapa.inteiro(a, "id");
        app.executar("animais.obter", DadosMapa.params("id", id), r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                return;
            }
            Map<String, Object> d = DadosMapa.mapa(r.getDados());
            List<Map<String, Object>> hist = DadosMapa.listaMapas(d.get("consultas"));

            JDialog dlg = new JDialog(app, IdiomaCliente.get("atend.prontuario") + " — " + DadosMapa.str(d, "nome"), true);
            JPanel raiz = new JPanel(new BorderLayout(0, 12));
            raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

            JPanel cab = Tema.cartao(null);
            cab.setLayout(new GridLayout(3, 1, 0, 4));
            JLabel nomeL = new JLabel(DadosMapa.str(d, "nome") + " (" + DadosMapa.str(d, "especie")
                    + " • " + DadosMapa.str(d, "raca") + ")", Icones.carregar("pacientes"), JLabel.LEFT);
            nomeL.setFont(Tema.fonte(Font.BOLD, 17f));
            JLabel infoL = new JLabel(IdiomaCliente.get("pacientes.peso") + ": " + DadosMapa.real(d, "peso") + " kg   •   "
                    + IdiomaCliente.get("pacientes.nascimento") + ": " + IdiomaCliente.data(DadosMapa.str(d, "dataNascimento"))
                    + "   •   " + IdiomaCliente.get("pacientes.idade") + ": " + formataIdade(d));
            infoL.putClientProperty("vetcore.tom", "suave");
            JLabel tutL = new JLabel(IdiomaCliente.get("pacientes.tutor") + ": " + DadosMapa.str(d, "tutorNome")
                    + "  (" + DadosMapa.str(d, "tutorTelefone") + ")");
            cab.add(nomeL);
            cab.add(infoL);
            cab.add(tutL);

            ModeloHistorico mHist = new ModeloHistorico(hist);
            JTable tabHist = new JTable(mHist);
            Tema.estilizaTabela(tabHist);
            tabHist.addMouseListener(new MouseAdapter()
            {   @Override
                public void mouseClicked(MouseEvent e)
                {   if (e.getClickCount() == 2 && tabHist.getSelectedRow() >= 0)
                        app.abrirAtendimento(DadosMapa.inteiro(hist.get(tabHist.getSelectedRow()), "id"));
                }
            });

            JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            botoes.setOpaque(false);
            JButton expBtn = Tema.botaoSecundario(IdiomaCliente.get("pacientes.exportar"));
            expBtn.setIcon(Icones.carregar("exportar"));
            expBtn.addActionListener(e -> app.exportarRelatorio("prontuario", DadosMapa.params("id", id)));
            JButton agBtn = Tema.botaoPrimario(IdiomaCliente.get("pacientes.agendar"));
            agBtn.setIcon(Icones.carregar("agenda"));
            agBtn.addActionListener(e -> { dlg.dispose(); app.abrirNovaConsulta(id); });
            JButton fechBtn = Tema.botaoSecundario(IdiomaCliente.get("comum.voltar"));
            fechBtn.addActionListener(e -> dlg.dispose());
            botoes.add(expBtn);
            botoes.add(agBtn);
            botoes.add(fechBtn);

            raiz.add(cab, BorderLayout.NORTH);
            raiz.add(new JScrollPane(tabHist), BorderLayout.CENTER);
            raiz.add(botoes, BorderLayout.SOUTH);
            dlg.setContentPane(raiz);
            Tema.aplicarNaArvore(dlg.getContentPane());
            dlg.setSize(820, 520);
            dlg.setLocationRelativeTo(app);
            dlg.setVisible(true);
        });
    }

    private void excluirSelecionado()
    {   Map<String, Object> a = selecionado();
        if (a == null)
            return;
        if (JOptionPane.showConfirmDialog(app,
                IdiomaCliente.get("pacientes.excluirTexto", DadosMapa.str(a, "nome"), "?"),
                IdiomaCliente.get("pacientes.excluirTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        app.executar("animais.excluir", DadosMapa.params("id", DadosMapa.inteiro(a, "id")), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   app.notificar(IdiomaCliente.get("comum.excluido"), false);
                recarregar();
            }
        });
    }

    static String formataIdade(Map<String, Object> m)
    {   if (m.get("idadeAnos") == null)
            return "-";
        int anos = DadosMapa.inteiro(m, "idadeAnos");
        int meses = DadosMapa.inteiro(m, "idadeMeses");
        String a = IdiomaCliente.get(anos == 1 ? "idade.ano" : "idade.anos", anos);
        String ms = IdiomaCliente.get(meses == 1 ? "idade.mes" : "idade.meses", meses);
        if (anos == 0) return ms;
        if (meses == 0) return a;
        return a + " " + IdiomaCliente.get("idade.e") + " " + ms;
    }

    @Override
    public void aplicaIdioma()
    {   buscarBtn.setText(IdiomaCliente.get("comum.atualizar"));
        novoBtn.setText(IdiomaCliente.get("pacientes.novo"));
        prontuarioBtn.setText(IdiomaCliente.get("pacientes.prontuario"));
        editarBtn.setText(IdiomaCliente.get("comum.editar"));
        excluirBtn.setText(IdiomaCliente.get("comum.excluir"));

        int sel = Math.max(0, especieCombo.getSelectedIndex());
        especieCombo.removeAllItems();
        especieCombo.addItem(IdiomaCliente.get("comum.todos"));
        for (String esp : ESPECIES)
            especieCombo.addItem(IdiomaCliente.get("especie." + esp));
        especieCombo.setSelectedIndex(Math.min(sel, ESPECIES.length));

        modelo.fireTableStructureChanged();
        totalLabel.setText(IdiomaCliente.get("pacientes.subtitulo", modelo.getRowCount()));
    }

    private static class ModeloPacientes extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = List.of();
        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 6; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] {
                "pacientes.nome", "pacientes.especie", "pacientes.raca",
                "pacientes.idade", "pacientes.peso", "pacientes.tutor" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return DadosMapa.str(m, "nome");
                case 1:
                {   String e = DadosMapa.str(m, "especie");
                    String t = IdiomaCliente.get("especie." + e);
                    return t.startsWith("especie.") ? e : t;
                }
                case 2: return DadosMapa.str(m, "raca");
                case 3: return formataIdade(m);
                case 4: return String.format(IdiomaCliente.getIdioma(), "%.2f kg", DadosMapa.real(m, "peso"));
                default: return DadosMapa.str(m, "tutorNome");
            }
        }
    }

    private static class ModeloHistorico extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private final List<Map<String, Object>> linhas;
        ModeloHistorico(List<Map<String, Object>> l) { this.linhas = l; }
        @Override public int getRowCount()           { return linhas.size(); }
        @Override public int getColumnCount()        { return 4; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] { "agenda.data", "usuarios.situacao", "agenda.veterinario", "atend.diagnostico" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return IdiomaCliente.dataHora(DadosMapa.str(m, "dataHora"));
                case 1: return IdiomaCliente.get("status." + DadosMapa.str(m, "status"));
                case 2: return DadosMapa.str(m, "vetNome");
                default: return DadosMapa.str(m, "diagnostico").isEmpty() ? DadosMapa.str(m, "observacoes") : DadosMapa.str(m, "diagnostico");
            }
        }
    }
}

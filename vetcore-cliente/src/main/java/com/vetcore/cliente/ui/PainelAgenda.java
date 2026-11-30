package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Modulo de Agenda em Swing: JTable de consultas com filtros por periodo,
 * status (JComboBox), veterinario (JComboBox) e busca textual, alem de acoes
 * de agendar, atender, reagendar, excluir e exportar o dia em .txt.
 */
public class PainelAgenda extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JLabel deLabel = new JLabel(), ateLabel = new JLabel();
    private final JTextField deField = new JTextField(9);
    private final JTextField ateField = new JTextField(9);
    private final JComboBox<String> statusCombo = new JComboBox<>();
    private final JComboBox<ItemCombo> vetCombo = new JComboBox<>();
    private final JTextField buscaField = new JTextField(14);
    private final JButton filtrarBtn = Tema.botaoSecundario("");
    private final JButton novaBtn = Tema.botaoPrimario("");
    private final JButton abrirBtn = Tema.botaoSecundario("");
    private final JButton reagendarBtn = Tema.botaoSecundario("");
    private final JButton excluirBtn = Tema.botaoPerigo("");
    private final JButton exportarBtn = Tema.botaoSecundario("");
    private final JLabel totalLabel = new JLabel();

    private final ModeloAgenda modelo = new ModeloAgenda();
    private final JTable tabela = new JTable(modelo);
    private List<Map<String, Object>> vetsCache = List.of();

    public PainelAgenda(TelaPrincipalCliente app)
    {   this.app = app;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        LocalDate hoje = LocalDate.now();
        deField.setText(hoje.minusDays(7).toString());
        ateField.setText(hoje.plusDays(30).toString());

        // Barra de filtros
        JPanel filtros = Tema.cartao(null);
        filtros.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtrarBtn.setIcon(Icones.carregar("buscar"));
        filtrarBtn.addActionListener(e -> carregarConsultas());
        buscaField.addActionListener(e -> carregarConsultas());
        deField.addActionListener(e -> carregarConsultas());
        ateField.addActionListener(e -> carregarConsultas());

        filtros.add(deLabel);
        filtros.add(deField);
        filtros.add(ateLabel);
        filtros.add(ateField);
        filtros.add(statusCombo);
        filtros.add(vetCombo);
        filtros.add(buscaField);
        filtros.add(filtrarBtn);

        // Barra de acoes
        JPanel acoes = new JPanel(new BorderLayout());
        acoes.setOpaque(false);
        JPanel esq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        esq.setOpaque(false);
        novaBtn.setIcon(Icones.carregar("adicionar"));
        abrirBtn.setIcon(Icones.carregar("editar"));
        reagendarBtn.setIcon(Icones.carregar("agenda"));
        excluirBtn.setIcon(Icones.carregar("excluir"));
        exportarBtn.setIcon(Icones.carregar("exportar"));

        novaBtn.addActionListener(e -> app.abrirNovaConsulta(null));
        abrirBtn.addActionListener(e -> abrirSelecionada());
        reagendarBtn.addActionListener(e -> reagendarSelecionada());
        excluirBtn.addActionListener(e -> excluirSelecionada());
        exportarBtn.addActionListener(e -> app.exportarRelatorio("agenda", DadosMapa.params("data", LocalDate.now().toString())));

        esq.add(novaBtn);
        esq.add(abrirBtn);
        esq.add(reagendarBtn);
        esq.add(excluirBtn);
        esq.add(exportarBtn);

        totalLabel.putClientProperty("vetcore.tom", "suave");
        acoes.add(esq, BorderLayout.WEST);
        acoes.add(totalLabel, BorderLayout.EAST);

        JPanel topo = new JPanel(new BorderLayout(0, 10));
        topo.setOpaque(false);
        topo.add(filtros, BorderLayout.NORTH);
        topo.add(acoes, BorderLayout.SOUTH);

        Tema.estilizaTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);
        tabela.getColumnModel().getColumn(5).setCellRenderer(new RenderStatus());
        tabela.addMouseListener(new MouseAdapter()
        {   @Override
            public void mouseClicked(MouseEvent e)
            {   if (e.getClickCount() == 2)
                    abrirSelecionada();
            }
        });

        add(topo, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        aplicaIdioma();
    }

    @Override
    public void recarregar()
    {   excluirBtn.setVisible(app.ehAdmin() || app.ehRecepcao());
        app.executar("veterinarios.listar", Map.of(), r ->
        {   if (r.isOk())
            {   vetsCache = DadosMapa.listaMapas(r.getDados());
                preencheComboVets();
            }
            carregarConsultas();
        });
    }

    private void preencheComboVets()
    {   ItemCombo sel = (ItemCombo) vetCombo.getSelectedItem();
        int selId = sel == null ? 0 : sel.id;
        vetCombo.removeAllItems();
        vetCombo.addItem(new ItemCombo(0, IdiomaCliente.get("agenda.todosVets")));
        for (Map<String, Object> v : vetsCache)
        {   ItemCombo ic = new ItemCombo(DadosMapa.inteiro(v, "id"), DadosMapa.str(v, "nome"));
            vetCombo.addItem(ic);
            if (ic.id == selId)
                vetCombo.setSelectedItem(ic);
        }
    }

    private void carregarConsultas()
    {   String[] codigosStatus = { "", "agendada", "realizada", "cancelada" };
        int idx = Math.max(0, statusCombo.getSelectedIndex());
        String status = idx < codigosStatus.length ? codigosStatus[idx] : "";
        ItemCombo vet = (ItemCombo) vetCombo.getSelectedItem();
        Map<String, String> p = DadosMapa.params(
                "de", deField.getText().trim(),
                "ate", ateField.getText().trim(),
                "status", status,
                "veterinarioId", vet != null && vet.id > 0 ? vet.id : "",
                "busca", buscaField.getText().trim());
        app.executar("consultas.listar", p, r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                return;
            }
            List<Map<String, Object>> lista = DadosMapa.listaMapas(r.getDados());
            modelo.atualiza(lista);
            totalLabel.setText(IdiomaCliente.get("agenda.nConsultas", lista.size()));
        });
    }

    private Map<String, Object> selecionada()
    {   int row = tabela.getSelectedRow();
        if (row < 0)
            return null;
        return modelo.get(tabela.convertRowIndexToModel(row));
    }

    private void abrirSelecionada()
    {   Map<String, Object> c = selecionada();
        if (c == null)
            return;
        app.abrirAtendimento(DadosMapa.inteiro(c, "id"));
    }

    private void reagendarSelecionada()
    {   Map<String, Object> c = selecionada();
        if (c == null)
            return;
        DialogoNovaConsulta dlg = new DialogoNovaConsulta(app, c, null);
        if (dlg.mostrar())
            carregarConsultas();
    }

    private void excluirSelecionada()
    {   Map<String, Object> c = selecionada();
        if (c == null)
            return;
        if (JOptionPane.showConfirmDialog(app, IdiomaCliente.get("atend.excluirTexto"),
                IdiomaCliente.get("atend.excluirTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        app.executar("consultas.excluir", DadosMapa.params("id", DadosMapa.inteiro(c, "id")), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   app.notificar(IdiomaCliente.get("comum.excluido"), false);
                carregarConsultas();
            }
        });
    }

    @Override
    public void aplicaIdioma()
    {   deLabel.setText(IdiomaCliente.get("agenda.de"));
        ateLabel.setText(IdiomaCliente.get("agenda.ate"));
        filtrarBtn.setText(IdiomaCliente.get("comum.atualizar"));
        novaBtn.setText(IdiomaCliente.get("agenda.nova"));
        abrirBtn.setText(IdiomaCliente.get("atend.abrir"));
        reagendarBtn.setText(IdiomaCliente.get("agenda.reagendar"));
        excluirBtn.setText(IdiomaCliente.get("comum.excluir"));
        exportarBtn.setText(IdiomaCliente.get("agenda.exportarDia"));

        int sel = Math.max(0, statusCombo.getSelectedIndex());
        statusCombo.removeAllItems();
        statusCombo.addItem(IdiomaCliente.get("agenda.todosStatus"));
        statusCombo.addItem(IdiomaCliente.get("status.agendada"));
        statusCombo.addItem(IdiomaCliente.get("status.realizada"));
        statusCombo.addItem(IdiomaCliente.get("status.cancelada"));
        statusCombo.setSelectedIndex(Math.min(sel, 3));

        preencheComboVets();
        modelo.fireTableStructureChanged();
        tabela.getColumnModel().getColumn(5).setCellRenderer(new RenderStatus());
        totalLabel.setText(IdiomaCliente.get("agenda.nConsultas", modelo.getRowCount()));
    }

    static class ItemCombo
    {   final int id;
        final String texto;
        ItemCombo(int id, String texto) { this.id = id; this.texto = texto; }
        @Override public String toString() { return texto; }
    }

    private static class ModeloAgenda extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = new ArrayList<>();

        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 6; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] {
                "agenda.data", "agenda.paciente", "pacientes.tutor",
                "agenda.veterinario", "atend.observacoes", "usuarios.situacao" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return IdiomaCliente.dataHora(DadosMapa.str(m, "dataHora"));
                case 1: return DadosMapa.str(m, "animalNome") + " (" + DadosMapa.str(m, "animalEspecie") + ")";
                case 2: return DadosMapa.str(m, "tutorNome");
                case 3: return DadosMapa.str(m, "vetNome");
                case 4: return DadosMapa.str(m, "observacoes");
                default: return DadosMapa.str(m, "status");
            }
        }
    }

    private static class RenderStatus extends DefaultTableCellRenderer
    {   private static final long serialVersionUID = 1L;
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c)
        {   JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
            String st = String.valueOf(v);
            lbl.setText(IdiomaCliente.get("status." + st));
            lbl.setFont(Tema.fonte(Font.BOLD, 12.5f));
            if (!sel)
            {   Color cor = "realizada".equals(st) ? Tema.sucesso()
                          : "cancelada".equals(st) ? Tema.perigo()
                          : Tema.primarioClaro();
                lbl.setForeground(cor);
            }
            return lbl;
        }
    }
}

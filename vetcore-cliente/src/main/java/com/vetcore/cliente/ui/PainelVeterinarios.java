package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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
 * Modulo do Corpo Clinico (Veterinarios) em Swing.
 * Consulta livre para todos os perfis; insercao, edicao e exclusao restritas a ADMIN.
 */
public class PainelVeterinarios extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JTextField buscaField = new JTextField(22);
    private final JButton buscarBtn = Tema.botaoSecundario("");
    private final JButton novoBtn = Tema.botaoPrimario("");
    private final JButton editarBtn = Tema.botaoSecundario("");
    private final JButton excluirBtn = Tema.botaoPerigo("");
    private final JLabel totalLabel = new JLabel();

    private final ModeloVets modelo = new ModeloVets();
    private final JTable tabela = new JTable(modelo);

    public PainelVeterinarios(TelaPrincipalCliente app)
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
        esq.add(buscaField);
        esq.add(buscarBtn);

        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        dir.setOpaque(false);
        novoBtn.setIcon(Icones.carregar("adicionar"));
        editarBtn.setIcon(Icones.carregar("editar"));
        excluirBtn.setIcon(Icones.carregar("excluir"));

        novoBtn.addActionListener(e -> abrirFormulario(null));
        editarBtn.addActionListener(e -> { Map<String, Object> v = selecionado(); if (v != null) abrirFormulario(v); });
        excluirBtn.addActionListener(e -> excluirSelecionado());

        dir.add(novoBtn);
        dir.add(editarBtn);
        dir.add(excluirBtn);

        totalLabel.putClientProperty("vetcore.tom", "suave");
        barra.add(esq, BorderLayout.WEST);
        barra.add(dir, BorderLayout.EAST);
        barra.add(totalLabel, BorderLayout.SOUTH);

        Tema.estilizaTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        aplicaIdioma();
    }

    @Override
    public void recarregar()
    {   boolean admin = app.ehAdmin();
        novoBtn.setVisible(admin);
        editarBtn.setVisible(admin);
        excluirBtn.setVisible(admin);
        app.executar("veterinarios.listar", DadosMapa.params("busca", buscaField.getText().trim()), r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                return;
            }
            List<Map<String, Object>> lista = DadosMapa.listaMapas(r.getDados());
            modelo.atualiza(lista);
            totalLabel.setText(IdiomaCliente.get("vets.subtitulo", lista.size()));
        });
    }

    private Map<String, Object> selecionado()
    {   int row = tabela.getSelectedRow();
        return row < 0 ? null : modelo.get(tabela.convertRowIndexToModel(row));
    }

    private void abrirFormulario(Map<String, Object> existente)
    {   JDialog dlg = new JDialog(app, IdiomaCliente.get(existente == null ? "vets.novo" : "vets.editar"), true);
        JTextField nomeF = new JTextField(DadosMapa.str(existente, "nome"), 24);
        JTextField crmvF = new JTextField(DadosMapa.str(existente, "crmv"), 18);
        JTextField espF  = new JTextField(DadosMapa.str(existente, "especialidade"), 24);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.fill = GridBagConstraints.HORIZONTAL;
        Object[][] linhas =
        {   { IdiomaCliente.get("vets.nome") + ":", nomeF },
            { "CRMV:", crmvF },
            { IdiomaCliente.get("vets.especialidade") + ":", espF }
        };
        for (int i = 0; i < linhas.length; i++)
        {   g.gridx = 0; g.gridy = i; g.weightx = 0; form.add(new JLabel((String) linhas[i][0]), g);
            g.gridx = 1; g.weightx = 1; form.add((java.awt.Component) linhas[i][1], g);
        }

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton canc = Tema.botaoSecundario(IdiomaCliente.get("comum.cancelar"));
        JButton salv = Tema.botaoPrimario(IdiomaCliente.get("comum.salvar"));
        canc.addActionListener(e -> dlg.dispose());
        salv.addActionListener(e ->
        {   Map<String, String> p = DadosMapa.params(
                    "id", existente == null ? "" : DadosMapa.inteiro(existente, "id"),
                    "nome", nomeF.getText().trim(),
                    "crmv", crmvF.getText().trim(),
                    "especialidade", espF.getText().trim());
            app.executar("veterinarios.salvar", p, r ->
            {   if (!r.isOk())
                    app.erroDialogo(r.getErro());
                else
                {   dlg.dispose();
                    app.notificar(IdiomaCliente.get("comum.salvo"), false);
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
    }

    private void excluirSelecionado()
    {   Map<String, Object> v = selecionado();
        if (v == null)
            return;
        if (JOptionPane.showConfirmDialog(app, IdiomaCliente.get("vets.excluirTexto", DadosMapa.str(v, "nome")),
                IdiomaCliente.get("vets.excluirTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        app.executar("veterinarios.excluir", DadosMapa.params("id", DadosMapa.inteiro(v, "id")), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   app.notificar(IdiomaCliente.get("comum.excluido"), false);
                recarregar();
            }
        });
    }

    @Override
    public void aplicaIdioma()
    {   buscarBtn.setText(IdiomaCliente.get("comum.atualizar"));
        novoBtn.setText(IdiomaCliente.get("vets.novo"));
        editarBtn.setText(IdiomaCliente.get("comum.editar"));
        excluirBtn.setText(IdiomaCliente.get("comum.excluir"));
        modelo.fireTableStructureChanged();
        totalLabel.setText(IdiomaCliente.get("vets.subtitulo", modelo.getRowCount()));
    }

    private static class ModeloVets extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = List.of();
        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 4; }

        @Override
        public String getColumnName(int c)
        {   switch (c)
            {   case 0: return IdiomaCliente.get("vets.nome");
                case 1: return "CRMV";
                case 2: return IdiomaCliente.get("vets.especialidade");
                default: return IdiomaCliente.get("painel.kpi.hoje");
            }
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return DadosMapa.str(m, "nome");
                case 1: return DadosMapa.str(m, "crmv");
                case 2:
                {   String e = DadosMapa.str(m, "especialidade");
                    return e.isEmpty() ? IdiomaCliente.get("vets.semEspecialidade") : e;
                }
                default: return IdiomaCliente.get("vets.hoje", DadosMapa.inteiro(m, "consultasHoje"));
            }
        }
    }
}

package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/**
 * Modulo de Tutores em Swing: JTable com busca, CRUD em JDialog modal,
 * visualizacao dos animais do tutor e exportacao em arquivo texto (.txt).
 */
public class PainelTutores extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JTextField buscaField = new JTextField(22);
    private final JButton buscarBtn = Tema.botaoSecundario("");
    private final JButton novoBtn = Tema.botaoPrimario("");
    private final JButton editarBtn = Tema.botaoSecundario("");
    private final JButton animaisBtn = Tema.botaoSecundario("");
    private final JButton excluirBtn = Tema.botaoPerigo("");
    private final JButton exportarBtn = Tema.botaoSecundario("");
    private final JLabel totalLabel = new JLabel();

    private final ModeloTutores modelo = new ModeloTutores();
    private final JTable tabela = new JTable(modelo);

    public PainelTutores(TelaPrincipalCliente app)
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
        animaisBtn.setIcon(Icones.carregar("pacientes"));
        excluirBtn.setIcon(Icones.carregar("excluir"));
        exportarBtn.setIcon(Icones.carregar("exportar"));

        novoBtn.addActionListener(e -> abrirFormulario(null));
        editarBtn.addActionListener(e -> { Map<String, Object> t = selecionado(); if (t != null) abrirFormulario(t); });
        animaisBtn.addActionListener(e -> verAnimais());
        excluirBtn.addActionListener(e -> excluirSelecionado());
        exportarBtn.addActionListener(e -> app.exportarRelatorio("tutores", Map.of()));

        dir.add(novoBtn);
        dir.add(editarBtn);
        dir.add(animaisBtn);
        dir.add(excluirBtn);
        dir.add(exportarBtn);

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
                    verAnimais();
            }
        });

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        aplicaIdioma();
    }

    @Override
    public void recarregar()
    {   app.executar("tutores.listar", DadosMapa.params("busca", buscaField.getText().trim()), r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                return;
            }
            List<Map<String, Object>> lista = DadosMapa.listaMapas(r.getDados());
            modelo.atualiza(lista);
            totalLabel.setText(IdiomaCliente.get("tutores.subtitulo", lista.size()));
        });
    }

    private Map<String, Object> selecionado()
    {   int row = tabela.getSelectedRow();
        return row < 0 ? null : modelo.get(tabela.convertRowIndexToModel(row));
    }

    private void abrirFormulario(Map<String, Object> existente)
    {   JDialog dlg = new JDialog(app, IdiomaCliente.get(existente == null ? "tutores.novo" : "tutores.editar"), true);
        JTextField nomeF = new JTextField(DadosMapa.str(existente, "nome"), 24);
        JTextField cpfF  = new JTextField(DadosMapa.str(existente, "cpf"), 18);
        JTextField telF  = new JTextField(DadosMapa.str(existente, "telefone"), 18);
        JTextField mailF = new JTextField(DadosMapa.str(existente, "email"), 24);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.fill = GridBagConstraints.HORIZONTAL;
        Object[][] linhas =
        {   { IdiomaCliente.get("tutores.nome") + ":", nomeF },
            { IdiomaCliente.get("tutores.cpf") + ":", cpfF },
            { IdiomaCliente.get("tutores.telefone") + ":", telF },
            { IdiomaCliente.get("tutores.email") + ":", mailF }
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
                    "cpf", cpfF.getText().trim(),
                    "telefone", telF.getText().trim(),
                    "email", mailF.getText().trim());
            app.executar("tutores.salvar", p, r ->
            {   if (!r.isOk())
                    app.erroDialogo(r.getErro());
                else
                {   dlg.dispose();
                    app.notificar(IdiomaCliente.get(existente == null ? "tutores.cadastrado" : "tutores.atualizado",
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
    }

    private void verAnimais()
    {   Map<String, Object> t = selecionado();
        if (t == null)
            return;
        app.executar("tutores.obter", DadosMapa.params("id", DadosMapa.inteiro(t, "id")), r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                return;
            }
            Map<String, Object> d = DadosMapa.mapa(r.getDados());
            List<Map<String, Object>> pets = DadosMapa.listaMapas(d.get("animais"));
            DefaultListModel<String> lm = new DefaultListModel<>();
            if (pets.isEmpty())
                lm.addElement(IdiomaCliente.get("tutores.semAnimais"));
            else
                for (Map<String, Object> a : pets)
                    lm.addElement(DadosMapa.str(a, "nome") + " — " + DadosMapa.str(a, "especie")
                            + " (" + DadosMapa.str(a, "raca") + ") • " + PainelPacientes.formataIdade(a));
            JList<String> jl = new JList<>(lm);
            JDialog dlg = new JDialog(app, DadosMapa.str(d, "nome") + " — " + IdiomaCliente.get("tutores.seusAnimais"), true);
            JPanel raiz = new JPanel(new BorderLayout(0, 10));
            raiz.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
            raiz.add(new JLabel(DadosMapa.str(d, "cpf") + "  •  " + DadosMapa.str(d, "telefone") + "  •  " + DadosMapa.str(d, "email")), BorderLayout.NORTH);
            raiz.add(new JScrollPane(jl), BorderLayout.CENTER);
            JButton ok = Tema.botaoPrimario(IdiomaCliente.get("comum.ok"));
            ok.addActionListener(e -> dlg.dispose());
            JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            pBtn.setOpaque(false);
            pBtn.add(ok);
            raiz.add(pBtn, BorderLayout.SOUTH);
            dlg.setContentPane(raiz);
            Tema.aplicarNaArvore(dlg.getContentPane());
            dlg.setSize(480, 320);
            dlg.setLocationRelativeTo(app);
            dlg.setVisible(true);
        });
    }

    private void excluirSelecionado()
    {   Map<String, Object> t = selecionado();
        if (t == null)
            return;
        if (JOptionPane.showConfirmDialog(app, IdiomaCliente.get("tutores.excluirTexto", DadosMapa.str(t, "nome")),
                IdiomaCliente.get("tutores.excluirTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        app.executar("tutores.excluir", DadosMapa.params("id", DadosMapa.inteiro(t, "id")), r ->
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
        novoBtn.setText(IdiomaCliente.get("tutores.novo"));
        editarBtn.setText(IdiomaCliente.get("comum.editar"));
        animaisBtn.setText(IdiomaCliente.get("tutores.verAnimais"));
        excluirBtn.setText(IdiomaCliente.get("comum.excluir"));
        exportarBtn.setText(IdiomaCliente.get("tutores.exportar"));
        modelo.fireTableStructureChanged();
        totalLabel.setText(IdiomaCliente.get("tutores.subtitulo", modelo.getRowCount()));
    }

    private static class ModeloTutores extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = List.of();
        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 5; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] { "tutores.nome", "tutores.cpf", "tutores.telefone", "tutores.email", "tutores.animais" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return DadosMapa.str(m, "nome");
                case 1: return DadosMapa.str(m, "cpf");
                case 2: return DadosMapa.str(m, "telefone");
                case 3: return DadosMapa.str(m, "email");
                default: return DadosMapa.inteiro(m, "qtdAnimais");
            }
        }
    }
}

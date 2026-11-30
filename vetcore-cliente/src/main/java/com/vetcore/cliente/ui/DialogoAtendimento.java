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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.AbstractTableModel;

/**
 * Dialogo modal de Atendimento Clinico:
 *  - diagnostico e prescricoes liberados apenas para ADMIN e VETERINARIO;
 *  - JTable de prescricoes com adicao/remocao;
 *  - finalizar atendimento, cancelar consulta e exportar receita .txt.
 */
public class DialogoAtendimento extends JDialog
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;
    private final int consultaId;
    private Map<String, Object> consulta = Map.of();

    private final JLabel cabecalhoLabel = new JLabel();
    private final JLabel subLabel = new JLabel();
    private final JTextArea diagArea = new JTextArea(4, 36);
    private final JTextArea obsArea = new JTextArea(3, 36);
    private final ModeloRx modeloRx = new ModeloRx();
    private final JTable tabelaRx = new JTable(modeloRx);

    private final JTextField medField = new JTextField(14);
    private final JTextField posField = new JTextField(18);
    private final JTextField diasField = new JTextField("7", 4);
    private final JButton addRxBtn = Tema.botaoPrimario("");
    private final JButton remRxBtn = Tema.botaoPerigo("");

    private final JButton salvarBtn = Tema.botaoSecundario("");
    private final JButton finalizarBtn = Tema.botaoPrimario("");
    private final JButton cancelarBtn = Tema.botaoPerigo("");
    private final JButton receitaBtn = Tema.botaoSecundario("");

    public DialogoAtendimento(TelaPrincipalCliente app, int consultaId)
    {   super(app, IdiomaCliente.get("atend.titulo") + " #" + consultaId, true);
        this.app = app;
        this.consultaId = consultaId;

        boolean podeClinico = app.ehAdmin() || app.ehVet();

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JPanel cab = Tema.cartao(null);
        cab.setLayout(new GridLayout(2, 1, 0, 4));
        cabecalhoLabel.setFont(Tema.fonte(Font.BOLD, 16f));
        subLabel.putClientProperty("vetcore.tom", "suave");
        cab.add(cabecalhoLabel);
        cab.add(subLabel);

        JPanel corpo = new JPanel(new BorderLayout(0, 12));
        corpo.setOpaque(false);

        JPanel textos = new JPanel(new GridLayout(1, 2, 12, 0));
        textos.setOpaque(false);

        JPanel pDiag = Tema.cartao(null);
        pDiag.setLayout(new BorderLayout(0, 6));
        JLabel lDiag = new JLabel(IdiomaCliente.get("atend.diagnostico"));
        lDiag.setFont(Tema.fonte(Font.BOLD, 13f));
        diagArea.setLineWrap(true);
        diagArea.setWrapStyleWord(true);
        diagArea.setEditable(podeClinico);
        pDiag.add(lDiag, BorderLayout.NORTH);
        pDiag.add(new JScrollPane(diagArea), BorderLayout.CENTER);
        if (!podeClinico)
        {   JLabel aviso = new JLabel(IdiomaCliente.get("atend.soVet"));
            aviso.putClientProperty("vetcore.tom", "aviso");
            pDiag.add(aviso, BorderLayout.SOUTH);
        }

        JPanel pObs = Tema.cartao(null);
        pObs.setLayout(new BorderLayout(0, 6));
        JLabel lObs = new JLabel(IdiomaCliente.get("atend.observacoes"));
        lObs.setFont(Tema.fonte(Font.BOLD, 13f));
        obsArea.setLineWrap(true);
        obsArea.setWrapStyleWord(true);
        pObs.add(lObs, BorderLayout.NORTH);
        pObs.add(new JScrollPane(obsArea), BorderLayout.CENTER);

        textos.add(pDiag);
        textos.add(pObs);

        // Bloco de prescricoes
        JPanel pRx = Tema.cartao(null);
        pRx.setLayout(new BorderLayout(0, 8));
        JLabel lRx = new JLabel(IdiomaCliente.get("atend.prescricoes"), Icones.carregar("veterinarios"), JLabel.LEFT);
        lRx.setFont(Tema.fonte(Font.BOLD, 13.5f));
        Tema.estilizaTabela(tabelaRx);
        JScrollPane scrollRx = new JScrollPane(tabelaRx);
        scrollRx.setPreferredSize(new Dimension(600, 150));

        JPanel formRx = new JPanel(new GridBagLayout());
        formRx.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 4, 2, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0; g.gridy = 0; formRx.add(new JLabel(IdiomaCliente.get("atend.medicamento")), g);
        g.gridx = 1; g.weightx = 0.4; formRx.add(medField, g);
        g.gridx = 2; g.weightx = 0; formRx.add(new JLabel(IdiomaCliente.get("atend.posologia")), g);
        g.gridx = 3; g.weightx = 0.5; formRx.add(posField, g);
        g.gridx = 4; g.weightx = 0; formRx.add(new JLabel(IdiomaCliente.get("atend.dias")), g);
        g.gridx = 5; g.weightx = 0.1; formRx.add(diasField, g);
        addRxBtn.setText(IdiomaCliente.get("atend.adicionarRx"));
        addRxBtn.setIcon(Icones.carregar("adicionar"));
        addRxBtn.addActionListener(e -> adicionarRx());
        remRxBtn.setText(IdiomaCliente.get("comum.excluir"));
        remRxBtn.setIcon(Icones.carregar("excluir"));
        remRxBtn.addActionListener(e -> removerRx());
        g.gridx = 6; g.weightx = 0; formRx.add(addRxBtn, g);
        g.gridx = 7; formRx.add(remRxBtn, g);
        formRx.setVisible(podeClinico);

        pRx.add(lRx, BorderLayout.NORTH);
        pRx.add(scrollRx, BorderLayout.CENTER);
        pRx.add(formRx, BorderLayout.SOUTH);

        corpo.add(textos, BorderLayout.NORTH);
        corpo.add(pRx, BorderLayout.CENTER);

        // Rodape
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        JPanel esq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        esq.setOpaque(false);
        receitaBtn.setText(IdiomaCliente.get("atend.exportarReceita"));
        receitaBtn.setIcon(Icones.carregar("exportar"));
        receitaBtn.addActionListener(e -> app.exportarRelatorio("receita", DadosMapa.params("id", consultaId)));
        cancelarBtn.setText(IdiomaCliente.get("atend.cancelarConsulta"));
        cancelarBtn.setIcon(Icones.carregar("excluir"));
        cancelarBtn.addActionListener(e -> cancelarConsulta());
        esq.add(receitaBtn);
        esq.add(cancelarBtn);

        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        dir.setOpaque(false);
        salvarBtn.setText(IdiomaCliente.get("comum.salvar"));
        salvarBtn.addActionListener(e -> salvar(null));
        finalizarBtn.setText(IdiomaCliente.get("atend.finalizar"));
        finalizarBtn.setIcon(Icones.carregar("iniciar"));
        finalizarBtn.setVisible(podeClinico);
        finalizarBtn.addActionListener(e -> salvar("realizada"));
        JButton fecharBtn = Tema.botaoSecundario(IdiomaCliente.get("comum.voltar"));
        fecharBtn.addActionListener(e -> dispose());
        dir.add(salvarBtn);
        dir.add(finalizarBtn);
        dir.add(fecharBtn);

        rodape.add(esq, BorderLayout.WEST);
        rodape.add(dir, BorderLayout.EAST);

        raiz.add(cab, BorderLayout.NORTH);
        raiz.add(corpo, BorderLayout.CENTER);
        raiz.add(rodape, BorderLayout.SOUTH);
        setContentPane(raiz);

        Tema.aplicarNaArvore(getContentPane());
        carregar();
        setSize(900, 620);
        setLocationRelativeTo(app);
    }

    private void carregar()
    {   app.executar("consultas.obter", DadosMapa.params("id", consultaId), r ->
        {   if (!r.isOk())
            {   app.erroDialogo(r.getErro());
                dispose();
                return;
            }
            preenche(DadosMapa.mapa(r.getDados()));
        });
    }

    private void preenche(Map<String, Object> c)
    {   this.consulta = c;
        String st = DadosMapa.str(c, "status");
        cabecalhoLabel.setText(DadosMapa.str(c, "animalNome") + " (" + DadosMapa.str(c, "animalEspecie")
                + ")  —  [" + IdiomaCliente.get("status." + st) + "]");
        subLabel.setText(IdiomaCliente.get("pacientes.tutor") + ": " + DadosMapa.str(c, "tutorNome")
                + "   •   " + IdiomaCliente.get("agenda.veterinario") + ": " + DadosMapa.str(c, "vetNome")
                + "   •   " + IdiomaCliente.dataHora(DadosMapa.str(c, "dataHora")));
        diagArea.setText(DadosMapa.str(c, "diagnostico"));
        obsArea.setText(DadosMapa.str(c, "observacoes"));
        modeloRx.atualiza(DadosMapa.listaMapas(c.get("prescricoes")));
        boolean cancelada = "cancelada".equals(st);
        cancelarBtn.setEnabled(!cancelada);
        finalizarBtn.setEnabled(!"realizada".equals(st) && !cancelada);
        addRxBtn.setEnabled(!cancelada);
    }

    private void salvar(String novoStatus)
    {   Map<String, String> p = DadosMapa.params("id", consultaId, "observacoes", obsArea.getText().trim());
        if (app.ehAdmin() || app.ehVet())
            p.put("diagnostico", diagArea.getText().trim());
        if (novoStatus != null)
            p.put("status", novoStatus);
        app.executar("consultas.salvar", p, r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   preenche(DadosMapa.mapa(r.getDados()));
                app.notificar(IdiomaCliente.get("realizada".equals(novoStatus) ? "atend.finalizada" : "comum.salvo"), false);
            }
        });
    }

    private void cancelarConsulta()
    {   if (JOptionPane.showConfirmDialog(this,
                IdiomaCliente.get("atend.cancelarTexto", DadosMapa.str(consulta, "animalNome")),
                IdiomaCliente.get("atend.cancelarTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        salvar("cancelada");
    }

    private void adicionarRx()
    {   String med = medField.getText().trim();
        if (med.isEmpty())
            return;
        app.executar("prescricoes.adicionar", DadosMapa.params(
                "consultaId", consultaId,
                "medicamento", med,
                "posologia", posField.getText().trim(),
                "duracaoDias", diasField.getText().trim()), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   medField.setText("");
                posField.setText("");
                preenche(DadosMapa.mapa(r.getDados()));
                app.notificar(IdiomaCliente.get("atend.rxAdicionada"), false);
            }
        });
    }

    private void removerRx()
    {   int row = tabelaRx.getSelectedRow();
        if (row < 0)
            return;
        int id = DadosMapa.inteiro(modeloRx.get(row), "id");
        app.executar("prescricoes.excluir", DadosMapa.params("id", id), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   preenche(DadosMapa.mapa(r.getDados()));
                app.notificar(IdiomaCliente.get("atend.rxRemovida"), false);
            }
        });
    }

    public void mostrar()
    {   setVisible(true);
    }

    private static class ModeloRx extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = List.of();
        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 3; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] { "atend.medicamento", "atend.posologia", "atend.dias" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return DadosMapa.str(m, "medicamento");
                case 1: return DadosMapa.str(m, "posologia");
                default: return IdiomaCliente.get("atend.porDias", DadosMapa.inteiro(m, "duracaoDias"));
            }
        }
    }
}

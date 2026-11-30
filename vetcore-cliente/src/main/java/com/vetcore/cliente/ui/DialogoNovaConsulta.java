package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;

/**
 * Dialogo modal para agendar nova consulta ou reagendar uma existente.
 * Busca em tempo real os horarios livres do veterinario (consultas.horarios)
 * e monta a grade visual de botoes de 30 em 30 minutos.
 */
public class DialogoNovaConsulta extends JDialog
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;
    private final Map<String, Object> existente;
    private final Integer animalPreId;

    private final JComboBox<PainelAgenda.ItemCombo> animalCombo = new JComboBox<>();
    private final JComboBox<PainelAgenda.ItemCombo> vetCombo = new JComboBox<>();
    private final JTextField dataField = new JTextField(10);
    private final JPanel gradeHorarios = new JPanel(new GridLayout(0, 5, 6, 6));
    private final JLabel infoHorarios = new JLabel(" ");
    private final JTextArea motivoArea = new JTextArea(3, 30);
    private final JButton salvarBtn = Tema.botaoPrimario("");

    private String horarioSelecionado = "";
    private boolean salvou;

    public DialogoNovaConsulta(TelaPrincipalCliente app, Map<String, Object> existente, Integer animalPreId)
    {   super(app, IdiomaCliente.get(existente == null ? "agenda.nova" : "agenda.reagendar"), true);
        this.app = app;
        this.existente = existente;
        this.animalPreId = animalPreId;

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        int y = 0;
        g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("agenda.paciente") + ":"), g);
        g.gridx = 1; g.weightx = 1; form.add(animalCombo, g);
        y++;

        g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("agenda.veterinario") + ":"), g);
        g.gridx = 1; g.weightx = 1; form.add(vetCombo, g);
        y++;

        JPanel dataBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dataBox.setOpaque(false);
        JButton antBtn = Tema.botaoSecundario("<");
        JButton proxBtn = Tema.botaoSecundario(">");
        JButton carregarBtn = Tema.botaoSecundario(IdiomaCliente.get("comum.atualizar"));
        antBtn.addActionListener(e -> deslocaDia(-1));
        proxBtn.addActionListener(e -> deslocaDia(1));
        carregarBtn.addActionListener(e -> carregarHorarios());
        dataField.addActionListener(e -> carregarHorarios());
        dataBox.add(antBtn);
        dataBox.add(dataField);
        dataBox.add(proxBtn);
        dataBox.add(carregarBtn);

        g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("agenda.data") + ":"), g);
        g.gridx = 1; g.weightx = 1; form.add(dataBox, g);
        y++;

        JPanel blocoHorarios = Tema.cartao(null);
        blocoHorarios.setLayout(new BorderLayout(0, 8));
        infoHorarios.putClientProperty("vetcore.tom", "suave");
        gradeHorarios.setOpaque(false);
        blocoHorarios.add(infoHorarios, BorderLayout.NORTH);
        blocoHorarios.add(gradeHorarios, BorderLayout.CENTER);
        blocoHorarios.setPreferredSize(new Dimension(480, 175));

        g.gridx = 0; g.gridy = y; g.gridwidth = 2;
        form.add(blocoHorarios, g);
        y++;

        g.gridwidth = 1; g.gridx = 0; g.gridy = y; g.weightx = 0;
        form.add(new JLabel(IdiomaCliente.get("agenda.motivo") + ":"), g);
        motivoArea.setLineWrap(true);
        motivoArea.setWrapStyleWord(true);
        g.gridx = 1; g.weightx = 1;
        form.add(new JScrollPane(motivoArea), g);

        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rodape.setOpaque(false);
        JButton cancelarBtn = Tema.botaoSecundario(IdiomaCliente.get("comum.cancelar"));
        cancelarBtn.addActionListener(e -> dispose());
        salvarBtn.setText(IdiomaCliente.get(existente == null ? "agenda.confirmar" : "agenda.confirmarReagendar"));
        salvarBtn.setIcon(Icones.carregar("agenda"));
        salvarBtn.addActionListener(e -> salvar());
        rodape.add(cancelarBtn);
        rodape.add(salvarBtn);

        raiz.add(form, BorderLayout.CENTER);
        raiz.add(rodape, BorderLayout.SOUTH);
        setContentPane(raiz);

        if (existente != null)
        {   String dh = DadosMapa.str(existente, "dataHora");
            dataField.setText(dh.length() >= 10 ? dh.substring(0, 10) : LocalDate.now().toString());
            motivoArea.setText(DadosMapa.str(existente, "observacoes"));
            animalCombo.setEnabled(false);
        }
        else
            dataField.setText(LocalDate.now().toString());

        vetCombo.addActionListener(e ->
        {   if (vetCombo.getSelectedItem() != null)
                carregarHorarios();
        });

        Tema.aplicarNaArvore(getContentPane());
        carregarListas();
        pack();
        setMinimumSize(new Dimension(580, 480));
        setLocationRelativeTo(app);
    }

    private void deslocaDia(int delta)
    {   try
        {   LocalDate d = LocalDate.parse(dataField.getText().trim()).plusDays(delta);
            dataField.setText(d.toString());
            carregarHorarios();
        }
        catch (Exception e)
        {   dataField.setText(LocalDate.now().toString());
        }
    }

    private void carregarListas()
    {   app.executar("animais.listar", Map.of(), r ->
        {   if (r.isOk())
            {   animalCombo.removeAllItems();
                int alvo = existente != null ? DadosMapa.inteiro(existente, "animalId")
                         : (animalPreId != null ? animalPreId : 0);
                for (Map<String, Object> a : DadosMapa.listaMapas(r.getDados()))
                {   PainelAgenda.ItemCombo ic = new PainelAgenda.ItemCombo(
                            DadosMapa.inteiro(a, "id"),
                            DadosMapa.str(a, "nome") + " — " + DadosMapa.str(a, "tutorNome"));
                    animalCombo.addItem(ic);
                    if (ic.id == alvo)
                        animalCombo.setSelectedItem(ic);
                }
            }
            app.executar("veterinarios.listar", Map.of(), rv ->
            {   if (rv.isOk())
                {   vetCombo.removeAllItems();
                    int alvoVet = existente != null ? DadosMapa.inteiro(existente, "veterinarioId") : 0;
                    for (Map<String, Object> v : DadosMapa.listaMapas(rv.getDados()))
                    {   PainelAgenda.ItemCombo ic = new PainelAgenda.ItemCombo(
                                DadosMapa.inteiro(v, "id"), DadosMapa.str(v, "nome"));
                        vetCombo.addItem(ic);
                        if (ic.id == alvoVet)
                            vetCombo.setSelectedItem(ic);
                    }
                }
                carregarHorarios();
            });
        });
    }

    private void carregarHorarios()
    {   PainelAgenda.ItemCombo vet = (PainelAgenda.ItemCombo) vetCombo.getSelectedItem();
        if (vet == null)
            return;
        Map<String, String> p = DadosMapa.params(
                "veterinarioId", vet.id,
                "data", dataField.getText().trim(),
                "ignorarId", existente == null ? "" : DadosMapa.inteiro(existente, "id"));
        app.executar("consultas.horarios", p, r ->
        {   gradeHorarios.removeAll();
            horarioSelecionado = "";
            if (!r.isOk())
            {   infoHorarios.setText(IdiomaCliente.erro(r.getErro()));
                gradeHorarios.revalidate();
                gradeHorarios.repaint();
                return;
            }
            List<Map<String, Object>> slots = DadosMapa.listaMapas(r.getDados());
            if (slots.isEmpty())
            {   infoHorarios.setText(IdiomaCliente.get("agenda.fechado"));
                gradeHorarios.revalidate();
                gradeHorarios.repaint();
                return;
            }
            int livres = 0;
            ButtonGroup grupo = new ButtonGroup();
            for (Map<String, Object> s : slots)
            {   boolean livre = DadosMapa.bool(s, "livre");
                String hora = DadosMapa.str(s, "hora");
                String dh = DadosMapa.str(s, "dataHora");
                if (livre) livres++;
                JToggleButton tb = new JToggleButton(hora);
                tb.setEnabled(livre);
                tb.setToolTipText(livre ? hora : IdiomaCliente.get(DadosMapa.bool(s, "passado") ? "agenda.passou" : "agenda.ocupado"));
                tb.addActionListener(e -> horarioSelecionado = dh);
                grupo.add(tb);
                gradeHorarios.add(tb);
            }
            infoHorarios.setText(IdiomaCliente.get("agenda.livres", livres));
            gradeHorarios.revalidate();
            gradeHorarios.repaint();
        });
    }

    private void salvar()
    {   PainelAgenda.ItemCombo animal = (PainelAgenda.ItemCombo) animalCombo.getSelectedItem();
        PainelAgenda.ItemCombo vet = (PainelAgenda.ItemCombo) vetCombo.getSelectedItem();
        if (animal == null || vet == null || horarioSelecionado.isEmpty())
        {   JOptionPane.showMessageDialog(this, IdiomaCliente.get("form.preencha"),
                    IdiomaCliente.get("comum.erro"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        String cmd = existente == null ? "consultas.agendar" : "consultas.salvar";
        Map<String, String> p = existente == null
                ? DadosMapa.params("animalId", animal.id, "veterinarioId", vet.id,
                                   "dataHora", horarioSelecionado, "observacoes", motivoArea.getText().trim())
                : DadosMapa.params("id", DadosMapa.inteiro(existente, "id"), "veterinarioId", vet.id,
                                   "dataHora", horarioSelecionado, "observacoes", motivoArea.getText().trim());
        app.executar(cmd, p, r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   salvou = true;
                app.notificar(IdiomaCliente.get(existente == null ? "agenda.agendada" : "agenda.reagendada",
                        animal.texto), false);
                dispose();
            }
        });
    }

    public boolean mostrar()
    {   setVisible(true);
        return salvou;
    }
}

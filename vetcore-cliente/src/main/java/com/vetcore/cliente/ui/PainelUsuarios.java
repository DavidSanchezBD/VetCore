package com.vetcore.cliente.ui;

import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/**
 * Modulo de Gestao de Usuarios e Acessos (exclusivo para ADMIN).
 * Permite criar/editar usuarios, vincular veterinario, redefinir senha com
 * senha temporaria aleatoria forte e excluir acessos.
 */
public class PainelUsuarios extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;
    private static final String[] PERFIS = { "ADMIN", "VETERINARIO", "RECEPCAO" };

    private final TelaPrincipalCliente app;

    private final JLabel avisoSegLabel = new JLabel();
    private final JButton novoBtn = Tema.botaoPrimario("");
    private final JButton editarBtn = Tema.botaoSecundario("");
    private final JButton redefinirBtn = Tema.botaoSecundario("");
    private final JButton excluirBtn = Tema.botaoPerigo("");

    private final ModeloUsuarios modelo = new ModeloUsuarios();
    private final JTable tabela = new JTable(modelo);

    public PainelUsuarios(TelaPrincipalCliente app)
    {   this.app = app;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel topo = Tema.cartao(null);
        topo.setLayout(new BorderLayout(8, 8));
        avisoSegLabel.setIcon(Icones.carregar("seguranca"));
        avisoSegLabel.putClientProperty("vetcore.tom", "suave");

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        botoes.setOpaque(false);
        novoBtn.setIcon(Icones.carregar("adicionar"));
        editarBtn.setIcon(Icones.carregar("editar"));
        redefinirBtn.setIcon(Icones.carregar("seguranca"));
        excluirBtn.setIcon(Icones.carregar("excluir"));

        novoBtn.addActionListener(e -> abrirFormulario(null));
        editarBtn.addActionListener(e -> { Map<String, Object> u = selecionado(); if (u != null) abrirFormulario(u); });
        redefinirBtn.addActionListener(e -> redefinirSenha());
        excluirBtn.addActionListener(e -> excluirSelecionado());

        botoes.add(novoBtn);
        botoes.add(editarBtn);
        botoes.add(redefinirBtn);
        botoes.add(excluirBtn);

        topo.add(avisoSegLabel, BorderLayout.NORTH);
        topo.add(botoes, BorderLayout.SOUTH);

        Tema.estilizaTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);

        add(topo, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        aplicaIdioma();
    }

    @Override
    public void recarregar()
    {   if (!app.ehAdmin())
            return;
        app.executar("usuarios.listar", Map.of(), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
                modelo.atualiza(DadosMapa.listaMapas(r.getDados()));
        });
    }

    private Map<String, Object> selecionado()
    {   int row = tabela.getSelectedRow();
        return row < 0 ? null : modelo.get(tabela.convertRowIndexToModel(row));
    }

    private void abrirFormulario(Map<String, Object> existente)
    {   app.executar("veterinarios.listar", Map.of(), rv ->
        {   List<Map<String, Object>> vets = rv.isOk() ? DadosMapa.listaMapas(rv.getDados()) : List.of();
            JDialog dlg = new JDialog(app, IdiomaCliente.get(existente == null ? "usuarios.novo" : "usuarios.editar"), true);

            JTextField nomeF = new JTextField(DadosMapa.str(existente, "nome"), 22);
            JTextField loginF = new JTextField(DadosMapa.str(existente, "login"), 18);
            JComboBox<String> perfilF = new JComboBox<>(PERFIS);
            if (existente != null)
                perfilF.setSelectedItem(DadosMapa.str(existente, "perfil"));

            JComboBox<PainelAgenda.ItemCombo> vetF = new JComboBox<>();
            vetF.addItem(new PainelAgenda.ItemCombo(0, "-"));
            int vetAlvo = existente == null ? 0 : DadosMapa.inteiro(existente, "veterinarioId");
            for (Map<String, Object> v : vets)
            {   PainelAgenda.ItemCombo ic = new PainelAgenda.ItemCombo(DadosMapa.inteiro(v, "id"), DadosMapa.str(v, "nome"));
                vetF.addItem(ic);
                if (ic.id == vetAlvo)
                    vetF.setSelectedItem(ic);
            }
            JPasswordField senhaF = new JPasswordField(18);
            JCheckBox ativoF = new JCheckBox(IdiomaCliente.get("usuarios.contaAtiva"),
                    existente == null || DadosMapa.bool(existente, "ativo"));

            JPanel form = new JPanel(new GridBagLayout());
            form.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(5, 5, 5, 5);
            g.fill = GridBagConstraints.HORIZONTAL;
            int y = 0;
            g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("usuarios.nome") + ":"), g);
            g.gridx = 1; g.weightx = 1; form.add(nomeF, g); y++;
            g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("usuarios.login") + ":"), g);
            g.gridx = 1; g.weightx = 1; form.add(loginF, g); y++;
            g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("usuarios.perfil") + ":"), g);
            g.gridx = 1; g.weightx = 1; form.add(perfilF, g); y++;
            g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("usuarios.vinculo") + ":"), g);
            g.gridx = 1; g.weightx = 1; form.add(vetF, g); y++;
            if (existente == null)
            {   g.gridx = 0; g.gridy = y; g.weightx = 0; form.add(new JLabel(IdiomaCliente.get("usuarios.senhaInicial") + ":"), g);
                g.gridx = 1; g.weightx = 1; form.add(senhaF, g); y++;
                JLabel ajuda = new JLabel(IdiomaCliente.get("usuarios.senhaInicialAjuda"));
                ajuda.putClientProperty("vetcore.tom", "suave");
                g.gridx = 1; g.gridy = y; form.add(ajuda, g); y++;
            }
            g.gridx = 1; g.gridy = y; form.add(ativoF, g);

            JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            JButton canc = Tema.botaoSecundario(IdiomaCliente.get("comum.cancelar"));
            JButton salv = Tema.botaoPrimario(IdiomaCliente.get("comum.salvar"));
            canc.addActionListener(e -> dlg.dispose());
            salv.addActionListener(e ->
            {   PainelAgenda.ItemCombo vt = (PainelAgenda.ItemCombo) vetF.getSelectedItem();
                char[] sChars = senhaF.getPassword();
                String senha = new String(sChars);
                java.util.Arrays.fill(sChars, '\0');
                Map<String, String> p = DadosMapa.params(
                        "id", existente == null ? "" : DadosMapa.inteiro(existente, "id"),
                        "nome", nomeF.getText().trim(),
                        "login", loginF.getText().trim(),
                        "perfil", String.valueOf(perfilF.getSelectedItem()),
                        "veterinarioId", vt != null && vt.id > 0 ? vt.id : "",
                        "ativo", String.valueOf(ativoF.isSelected()),
                        "senha", senha);
                app.executar("usuarios.salvar", p, r ->
                {   if (!r.isOk())
                        app.erroDialogo(r.getErro());
                    else
                    {   dlg.dispose();
                        Map<String, Object> d = DadosMapa.mapa(r.getDados());
                        String temp = DadosMapa.str(d, "senhaTemporaria");
                        if (!temp.isEmpty())
                            mostraSenhaTemporaria(DadosMapa.str(d, "login"), temp);
                        else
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
        });
    }

    private void redefinirSenha()
    {   Map<String, Object> u = selecionado();
        if (u == null)
            return;
        if (JOptionPane.showConfirmDialog(app, IdiomaCliente.get("usuarios.redefinirTexto", DadosMapa.str(u, "nome")),
                IdiomaCliente.get("usuarios.redefinirTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        app.executar("usuarios.redefinirSenha", DadosMapa.params("id", DadosMapa.inteiro(u, "id")), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   Map<String, Object> d = DadosMapa.mapa(r.getDados());
                mostraSenhaTemporaria(DadosMapa.str(d, "login"), DadosMapa.str(d, "senhaTemporaria"));
            }
        });
    }

    private void mostraSenhaTemporaria(String login, String senha)
    {   Object[] opcoes = { IdiomaCliente.get("usuarios.copiar"), IdiomaCliente.get("comum.ok") };
        int op = JOptionPane.showOptionDialog(app,
                IdiomaCliente.get("usuarios.temporariaTexto", login) + "\n\n    " + senha + "\n\n"
                + IdiomaCliente.get("usuarios.temporariaAviso"),
                IdiomaCliente.get("usuarios.temporariaTitulo"), JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE, Icones.carregar("seguranca"), opcoes, opcoes[0]);
        if (op == 0)
        {   Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(senha), null);
            app.notificar(IdiomaCliente.get("usuarios.copiada"), false);
        }
    }

    private void excluirSelecionado()
    {   Map<String, Object> u = selecionado();
        if (u == null)
            return;
        if (JOptionPane.showConfirmDialog(app, IdiomaCliente.get("usuarios.excluirTexto", DadosMapa.str(u, "nome")),
                IdiomaCliente.get("usuarios.excluirTitulo"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION)
            return;
        app.executar("usuarios.excluir", DadosMapa.params("id", DadosMapa.inteiro(u, "id")), r ->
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
    {   avisoSegLabel.setText(IdiomaCliente.get("usuarios.seguranca"));
        novoBtn.setText(IdiomaCliente.get("usuarios.novo"));
        editarBtn.setText(IdiomaCliente.get("comum.editar"));
        redefinirBtn.setText(IdiomaCliente.get("usuarios.redefinir"));
        excluirBtn.setText(IdiomaCliente.get("comum.excluir"));
        modelo.fireTableStructureChanged();
    }

    private static class ModeloUsuarios extends AbstractTableModel
    {   private static final long serialVersionUID = 1L;
        private List<Map<String, Object>> linhas = List.of();
        void atualiza(List<Map<String, Object>> l)  { linhas = l; fireTableDataChanged(); }
        Map<String, Object> get(int i)              { return linhas.get(i); }
        @Override public int getRowCount()          { return linhas.size(); }
        @Override public int getColumnCount()       { return 6; }

        @Override
        public String getColumnName(int c)
        {   return IdiomaCliente.get(new String[] {
                "usuarios.nome", "usuarios.login", "usuarios.perfil",
                "usuarios.situacao", "usuarios.ultimoAcesso", "usuarios.senhaAlterada" }[c]);
        }

        @Override
        public Object getValueAt(int r, int c)
        {   Map<String, Object> m = linhas.get(r);
            switch (c)
            {   case 0: return DadosMapa.str(m, "nome");
                case 1: return DadosMapa.str(m, "login");
                case 2: return IdiomaCliente.get("perfil." + DadosMapa.str(m, "perfil"));
                case 3:
                {   if (DadosMapa.bool(m, "bloqueado")) return IdiomaCliente.get("usuarios.bloqueado");
                    return IdiomaCliente.get(DadosMapa.bool(m, "ativo") ? "usuarios.ativo" : "usuarios.inativo");
                }
                case 4:
                {   String u = DadosMapa.str(m, "ultimoAcesso");
                    return u.isEmpty() ? IdiomaCliente.get("usuarios.nunca") : IdiomaCliente.dataHora(u);
                }
                default:
                {   String s = DadosMapa.str(m, "senhaAlteradaEm");
                    return s.isEmpty() ? "-" : IdiomaCliente.data(s);
                }
            }
        }
    }
}

package com.vetcore.servidor.gui;

import com.vetcore.comum.ui.Icones;
import com.vetcore.servidor.Configuracao;
import com.vetcore.servidor.Idioma;
import com.vetcore.servidor.bd.ConexaoBD;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Dialogo MODAL para configurar a conexao com o MySQL.
 * A senha e digitada num JPasswordField (aula 14), lida como char[] e
 * gravada CIFRADA com AES no arquivo de configuracao.
 */
public class DialogoBanco extends JDialog
{   private static final long serialVersionUID = 1L;

    private final Configuracao config;
    private final JTextField hostField = new JTextField(16);
    private final JTextField portaField = new JTextField(6);
    private final JTextField bancoField = new JTextField(16);
    private final JTextField usuarioField = new JTextField(16);
    private final JPasswordField senhaField = new JPasswordField(16);
    private final JLabel statusLabel = new JLabel(" ");
    private boolean salvou;

    public DialogoBanco(JFrame dono, Configuracao config)
    {   super(dono, Idioma.get("banco.titulo"), true);
        this.config = config;

        hostField.setText(config.get("db.host"));
        portaField.setText(config.get("db.porta"));
        bancoField.setText(config.get("db.nome"));
        usuarioField.setText(config.get("db.usuario"));
        senhaField.setText(config.getSenhaBanco());

        JPanel campos = new JPanel(new GridLayout(5, 2, 8, 8));
        campos.add(new JLabel(Idioma.get("banco.host")));     campos.add(hostField);
        campos.add(new JLabel(Idioma.get("banco.porta")));    campos.add(portaField);
        campos.add(new JLabel(Idioma.get("banco.nome")));     campos.add(bancoField);
        campos.add(new JLabel(Idioma.get("banco.usuario")));  campos.add(usuarioField);
        campos.add(new JLabel(Idioma.get("banco.senha")));    campos.add(senhaField);

        JButton testar = new JButton(Idioma.get("banco.testar"));
        JButton salvar = new JButton(Idioma.get("comum.salvar"));
        JButton cancelar = new JButton(Idioma.get("comum.cancelar"));
        testar.addActionListener(e -> testar());
        salvar.addActionListener(e -> salvar());
        cancelar.addActionListener(e -> dispose());
        senhaField.addActionListener(e -> salvar());      // Enter na senha salva

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botoes.add(testar);
        botoes.add(salvar);
        botoes.add(cancelar);

        JPanel sul = new JPanel(new BorderLayout());
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        sul.add(statusLabel, BorderLayout.CENTER);
        sul.add(botoes, BorderLayout.SOUTH);

        JPanel raiz = new JPanel(new BorderLayout(10, 10));
        raiz.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 14));
        JLabel dica = new JLabel("<html>" + Idioma.get("banco.dica") + "</html>", Icones.carregar("banco"), JLabel.LEFT);
        dica.setIconTextGap(10);
        dica.setForeground(new Color(90, 90, 110));
        raiz.add(dica, BorderLayout.NORTH);
        raiz.add(campos, BorderLayout.CENTER);
        raiz.add(sul, BorderLayout.SOUTH);
        setContentPane(raiz);
        getRootPane().setDefaultButton(salvar);
        pack();
        setResizable(false);
        setLocationRelativeTo(dono);
    }

    private void copiaParaConfig() throws IOException
    {   config.set("db.host", hostField.getText());
        config.set("db.porta", portaField.getText());
        config.set("db.nome", bancoField.getText());
        config.set("db.usuario", usuarioField.getText());
        char[] senha = senhaField.getPassword();
        config.setSenhaBanco(new String(senha));
        java.util.Arrays.fill(senha, '\0');               // apaga a senha da memoria
    }

    private void testar()
    {   try
        {   copiaParaConfig();
            ConexaoBD.configurar(config);
            String versao = ConexaoBD.testar();
            statusLabel.setForeground(new Color(0, 130, 70));
            statusLabel.setText(Idioma.get("banco.ok", versao));
        }
        catch (SQLException | IOException e)
        {   statusLabel.setForeground(new Color(190, 30, 45));
            statusLabel.setText("<html>" + Idioma.get("banco.falhou") + "<br>" + e.getMessage() + "</html>");
            pack();
        }
    }

    private void salvar()
    {   try
        {   copiaParaConfig();
            config.salvar();
            ConexaoBD.configurar(config);
            salvou = true;
            dispose();
        }
        catch (IOException e)
        {   JOptionPane.showMessageDialog(this, e.getMessage(), Idioma.get("comum.erro"), JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Mostra o dialogo e devolve true se o usuario salvou. */
    public boolean mostrar()
    {   setVisible(true);       // bloqueia ate fechar (modal)
        return salvou;
    }
}

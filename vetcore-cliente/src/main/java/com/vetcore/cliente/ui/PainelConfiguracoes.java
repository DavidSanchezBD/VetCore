package com.vetcore.cliente.ui;

import com.vetcore.cliente.Exportador;
import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.comum.ui.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Modulo de Configuracoes em Swing:
 *  - Troca de senha com 3 JPasswordField, medidor visual de forca e validacao;
 *  - Seletor de idioma (5 idiomas com troca imediata);
 *  - Alternancia de tema Claro/Escuro;
 *  - Detalhes da conexao cifrada (RSA-2048 + AES-128 + CRC-8) e pasta de relatorios.
 */
public class PainelConfiguracoes extends JPanel implements PainelModulo
{   private static final long serialVersionUID = 1L;

    private final TelaPrincipalCliente app;

    private final JLabel titSenha = new JLabel();
    private final JLabel lAtual = new JLabel(), lNova = new JLabel(), lConf = new JLabel(), lForca = new JLabel();
    private final JPasswordField atualField = new JPasswordField(20);
    private final JPasswordField novaField = new JPasswordField(20);
    private final JPasswordField confField = new JPasswordField(20);
    private final JProgressBar forcaBar = new JProgressBar(0, 4);
    private final JButton salvarSenhaBtn = Tema.botaoPrimario("");

    private final JLabel titAparencia = new JLabel();
    private final JLabel lIdioma = new JLabel(), lIdiomaAjuda = new JLabel(), lTema = new JLabel();
    private final JComboBox<Locale> idiomaCombo = new JComboBox<>(IdiomaCliente.SUPORTADOS);
    private final JButton temaEscuroBtn = Tema.botaoSecundario("");
    private final JButton temaClaroBtn = Tema.botaoSecundario("");

    private final JLabel titSeg = new JLabel();
    private final JLabel srvInfoLabel = new JLabel();
    private final JLabel cifraInfoLabel = new JLabel();
    private final JLabel chaveInfoLabel = new JLabel();
    private final JLabel segTextoLabel = new JLabel();
    private final JLabel pastaInfoLabel = new JLabel();
    private final JButton abrirPastaBtn = Tema.botaoSecundario("");

    public PainelConfiguracoes(TelaPrincipalCliente app)
    {   this.app = app;
        setLayout(new GridLayout(1, 2, 16, 0));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Coluna esquerda: Trocar senha
        JPanel cardSenha = Tema.cartao(null);
        cardSenha.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        titSenha.setFont(Tema.fonte(Font.BOLD, 16f));
        titSenha.setIcon(Icones.carregar("seguranca"));
        forcaBar.setStringPainted(true);
        novaField.getDocument().addDocumentListener(new DocumentListener()
        {   @Override public void insertUpdate(DocumentEvent e)  { atualizaForca(); }
            @Override public void removeUpdate(DocumentEvent e)  { atualizaForca(); }
            @Override public void changedUpdate(DocumentEvent e) { atualizaForca(); }
        });
        salvarSenhaBtn.setIcon(Icones.carregar("seguranca"));
        salvarSenhaBtn.addActionListener(e -> trocarSenha());

        int y = 0;
        g.gridx = 0; g.gridy = y++; cardSenha.add(titSenha, g);
        g.gridy = y++; cardSenha.add(lAtual, g);
        g.gridy = y++; cardSenha.add(atualField, g);
        g.gridy = y++; cardSenha.add(lNova, g);
        g.gridy = y++; cardSenha.add(novaField, g);
        g.gridy = y++; cardSenha.add(lForca, g);
        g.gridy = y++; cardSenha.add(forcaBar, g);
        g.gridy = y++; cardSenha.add(lConf, g);
        g.gridy = y++; cardSenha.add(confField, g);
        g.gridy = y++; g.insets = new Insets(14, 6, 6, 6);
        cardSenha.add(salvarSenhaBtn, g);
        g.gridy = y; g.weighty = 1;
        JPanel espaco = new JPanel();
        espaco.setOpaque(false);
        cardSenha.add(espaco, g);

        // Coluna direita: Idioma/Tema + Seguranca/Relatorios
        JPanel colDir = new JPanel(new GridLayout(2, 1, 0, 14));
        colDir.setOpaque(false);

        JPanel cardAp = Tema.cartao(null);
        cardAp.setLayout(new GridBagLayout());
        GridBagConstraints ag = new GridBagConstraints();
        ag.insets = new Insets(5, 6, 5, 6);
        ag.fill = GridBagConstraints.HORIZONTAL;
        ag.weightx = 1;

        titAparencia.setFont(Tema.fonte(Font.BOLD, 16f));
        titAparencia.setIcon(Icones.carregar("idioma"));
        lIdiomaAjuda.putClientProperty("vetcore.tom", "suave");
        idiomaCombo.setRenderer(new DefaultListCellRenderer()
        {   private static final long serialVersionUID = 1L;
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object v, int i, boolean s, boolean f)
            {   super.getListCellRendererComponent(list, v, i, s, f);
                if (v instanceof Locale)
                    setText(IdiomaCliente.nomeNativo((Locale) v));
                return this;
            }
        });
        idiomaCombo.addActionListener(e ->
        {   Locale l = (Locale) idiomaCombo.getSelectedItem();
            if (l != null && !l.equals(IdiomaCliente.getIdioma()))
                app.trocarIdioma(l);
        });

        JPanel botoesTema = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botoesTema.setOpaque(false);
        temaEscuroBtn.setIcon(Icones.carregar("tema"));
        temaClaroBtn.setIcon(Icones.carregar("tema"));
        temaEscuroBtn.addActionListener(e -> { if (!Tema.isEscuro()) app.alternarTema(); });
        temaClaroBtn.addActionListener(e -> { if (Tema.isEscuro()) app.alternarTema(); });
        botoesTema.add(temaEscuroBtn);
        botoesTema.add(temaClaroBtn);

        int ay = 0;
        ag.gridx = 0; ag.gridy = ay++; cardAp.add(titAparencia, ag);
        ag.gridy = ay++; cardAp.add(lIdioma, ag);
        ag.gridy = ay++; cardAp.add(idiomaCombo, ag);
        ag.gridy = ay++; cardAp.add(lIdiomaAjuda, ag);
        ag.gridy = ay++; cardAp.add(lTema, ag);
        ag.gridy = ay;   cardAp.add(botoesTema, ag);

        JPanel cardSeg = Tema.cartao(null);
        cardSeg.setLayout(new GridLayout(6, 1, 0, 4));
        titSeg.setFont(Tema.fonte(Font.BOLD, 16f));
        titSeg.setIcon(Icones.carregar("servidor"));
        segTextoLabel.putClientProperty("vetcore.tom", "suave");
        pastaInfoLabel.putClientProperty("vetcore.tom", "suave");
        abrirPastaBtn.setIcon(Icones.carregar("exportar"));
        abrirPastaBtn.addActionListener(e -> Exportador.abrirPasta());
        JPanel pPasta = new JPanel(new BorderLayout(8, 0));
        pPasta.setOpaque(false);
        pPasta.add(pastaInfoLabel, BorderLayout.CENTER);
        pPasta.add(abrirPastaBtn, BorderLayout.EAST);

        cardSeg.add(titSeg);
        cardSeg.add(srvInfoLabel);
        cardSeg.add(cifraInfoLabel);
        cardSeg.add(chaveInfoLabel);
        cardSeg.add(segTextoLabel);
        cardSeg.add(pPasta);

        colDir.add(cardAp);
        colDir.add(cardSeg);

        add(cardSenha);
        add(colDir);
        aplicaIdioma();
    }

    private void atualizaForca()
    {   char[] chars = novaField.getPassword();
        String s = new String(chars);
        java.util.Arrays.fill(chars, '\0');
        int p = 0;
        if (s.length() >= 8) p++;
        if (s.length() >= 12) p++;
        if (s.chars().anyMatch(Character::isUpperCase) && s.chars().anyMatch(Character::isLowerCase)) p++;
        if (s.chars().anyMatch(Character::isDigit) && s.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) p++;
        forcaBar.setValue(p);
        forcaBar.setString(IdiomaCliente.get("senha.forca" + p));
    }

    private void trocarSenha()
    {   char[] aC = atualField.getPassword(), nC = novaField.getPassword(), cC = confField.getPassword();
        String atual = new String(aC), nova = new String(nC), conf = new String(cC);
        java.util.Arrays.fill(aC, '\0');
        java.util.Arrays.fill(nC, '\0');
        java.util.Arrays.fill(cC, '\0');

        if (!nova.equals(conf))
        {   JOptionPane.showMessageDialog(app, IdiomaCliente.get("senha.naoConfere"),
                    IdiomaCliente.get("comum.erro"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        app.executar("sessao.alterarSenha", DadosMapa.params("atual", atual, "nova", nova), r ->
        {   if (!r.isOk())
                app.erroDialogo(r.getErro());
            else
            {   atualField.setText("");
                novaField.setText("");
                confField.setText("");
                JOptionPane.showMessageDialog(app, IdiomaCliente.get("senha.alterada"),
                        IdiomaCliente.get("config.trocarSenha"), JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    @Override
    public void recarregar()
    {   srvInfoLabel.setText(IdiomaCliente.get("config.servidor") + ": "
                + app.getConexao().getHost() + ":" + app.getConexao().getPorta());
        cifraInfoLabel.setText(IdiomaCliente.get("config.cifra") + ": RSA-2048 (OAEP) + AES-128-CBC + CRC-8");
        chaveInfoLabel.setText(IdiomaCliente.get("config.chave") + ": " + app.getConexao().getImpressaoDigital());
        pastaInfoLabel.setText(IdiomaCliente.get("config.relatorios") + ": " + Exportador.pasta().getAbsolutePath());
        idiomaCombo.setSelectedItem(IdiomaCliente.getIdioma());
    }

    @Override
    public void aplicaIdioma()
    {   titSenha.setText(IdiomaCliente.get("config.trocarSenha"));
        lAtual.setText(IdiomaCliente.get("config.senhaAtual") + ":");
        lNova.setText(IdiomaCliente.get("config.senhaNova") + ":");
        lConf.setText(IdiomaCliente.get("config.senhaConfirma") + ":");
        lForca.setText(IdiomaCliente.get("senha.forca") + ":");
        salvarSenhaBtn.setText(IdiomaCliente.get("config.salvarSenha"));

        titAparencia.setText(IdiomaCliente.get("config.idioma") + " & " + IdiomaCliente.get("config.tema"));
        lIdioma.setText(IdiomaCliente.get("config.idioma") + ":");
        lIdiomaAjuda.setText("<html>" + IdiomaCliente.get("config.idiomaAjuda") + "</html>");
        lTema.setText(IdiomaCliente.get("config.tema") + ":");
        temaEscuroBtn.setText(IdiomaCliente.get("config.escuro"));
        temaClaroBtn.setText(IdiomaCliente.get("config.claro"));

        titSeg.setText(IdiomaCliente.get("config.seguranca"));
        segTextoLabel.setText("<html>" + IdiomaCliente.get("config.segurancaTexto") + "</html>");
        abrirPastaBtn.setText(IdiomaCliente.get("config.abrirPasta"));
        atualizaForca();
        recarregar();
    }
}

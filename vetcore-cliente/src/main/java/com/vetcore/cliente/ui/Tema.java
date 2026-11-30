package com.vetcore.cliente.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Paleta e utilitarios visuais do Cliente Swing (100% Java puro, sem bibliotecas externas).
 * Suporta alternancia ao vivo entre tema Escuro (Tokyo Night, harmonizado com a TelaServidor)
 * e tema Claro.
 */
public final class Tema
{   private static boolean escuro = true;
    private static final List<Runnable> ouvintes = new ArrayList<>();

    private Tema() { }

    public static boolean isEscuro()        { return escuro; }
    public static String nome()             { return escuro ? "escuro" : "claro"; }

    public static void setEscuro(boolean valor)
    {   escuro = valor;
        for (Runnable r : new ArrayList<>(ouvintes))
            r.run();
    }

    public static void aoMudar(Runnable r)
    {   if (r != null && !ouvintes.contains(r))
            ouvintes.add(r);
    }

    // =====================================================================
    //  Cores dinamicas conforme o tema ativo
    // =====================================================================

    public static Color fundo()             { return escuro ? new Color(22, 23, 33)    : new Color(243, 245, 250); }
    public static Color superficie()        { return escuro ? new Color(30, 32, 46)    : Color.WHITE; }
    public static Color superficieAlt()     { return escuro ? new Color(38, 41, 59)    : new Color(236, 240, 248); }
    public static Color barraLateral()      { return escuro ? new Color(18, 19, 28)    : new Color(26, 29, 44); }
    public static Color barraLateralAtivo() { return escuro ? new Color(46, 52, 78)    : new Color(45, 53, 82); }
    public static Color borda()             { return escuro ? new Color(54, 59, 84)    : new Color(214, 220, 232); }
    public static Color texto()             { return escuro ? new Color(224, 230, 248) : new Color(28, 32, 46); }
    public static Color textoSuave()        { return escuro ? new Color(154, 165, 200) : new Color(96, 106, 130); }
    public static Color campoFundo()        { return escuro ? new Color(24, 26, 38)    : Color.WHITE; }
    public static Color selecaoFundo()      { return escuro ? new Color(56, 74, 122)   : new Color(219, 232, 255); }
    public static Color selecaoTexto()      { return escuro ? Color.WHITE              : new Color(20, 30, 60); }

    public static Color primario()          { return new Color(88, 130, 240); }
    public static Color primarioClaro()     { return new Color(122, 162, 247); }
    public static Color sucesso()           { return escuro ? new Color(115, 218, 146) : new Color(30, 142, 68); }
    public static Color perigo()            { return escuro ? new Color(247, 118, 142) : new Color(200, 48, 68); }
    public static Color aviso()             { return escuro ? new Color(224, 175, 104) : new Color(185, 115, 10); }
    public static Color roxo()              { return escuro ? new Color(187, 154, 247) : new Color(120, 82, 200); }

    // =====================================================================
    //  Fontes e bordas
    // =====================================================================

    public static Font fonte(int estilo, float tamanho)
    {   return new Font(Font.SANS_SERIF, estilo, Math.round(tamanho));
    }

    public static Border bordaCartao()
    {   return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borda(), 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static Border bordaCampo()
    {   return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borda(), 1),
                BorderFactory.createEmptyBorder(6, 9, 6, 9));
    }

    // =====================================================================
    //  Estilizacao de componentes Swing
    // =====================================================================

    public static JButton botaoPrimario(String texto)
    {   JButton b = new JButton(texto);
        b.putClientProperty("vetcore.tipo", "primario");
        estilizaBotao(b);
        return b;
    }

    public static JButton botaoPerigo(String texto)
    {   JButton b = new JButton(texto);
        b.putClientProperty("vetcore.tipo", "perigo");
        estilizaBotao(b);
        return b;
    }

    public static JButton botaoSecundario(String texto)
    {   JButton b = new JButton(texto);
        b.putClientProperty("vetcore.tipo", "secundario");
        estilizaBotao(b);
        return b;
    }

    public static void estilizaBotao(JButton b)
    {   String tipo = String.valueOf(b.getClientProperty("vetcore.tipo"));
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(fonte(Font.BOLD, 12.5f));
        b.setMargin(new Insets(6, 12, 6, 12));
        if ("primario".equals(tipo))
        {   b.setBackground(primario());
            b.setForeground(Color.WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(primario().darker(), 1),
                    BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        }
        else if ("perigo".equals(tipo))
        {   b.setBackground(new Color(195, 52, 74));
            b.setForeground(Color.WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(155, 38, 56), 1),
                    BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        }
        else if ("nav".equals(tipo))
        {   boolean ativo = Boolean.TRUE.equals(b.getClientProperty("vetcore.ativo"));
            b.setBackground(ativo ? barraLateralAtivo() : barraLateral());
            b.setForeground(ativo ? Color.WHITE : new Color(185, 194, 224));
            b.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 12));
        }
        else
        {   b.setBackground(superficieAlt());
            b.setForeground(texto());
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(borda(), 1),
                    BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        }
    }

    public static void estilizaTabela(JTable t)
    {   t.setRowHeight(28);
        t.setShowVerticalLines(false);
        t.setGridColor(borda());
        t.setBackground(superficie());
        t.setForeground(texto());
        t.setSelectionBackground(selecaoFundo());
        t.setSelectionForeground(selecaoTexto());
        t.setFont(fonte(Font.PLAIN, 13f));
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        JTableHeader h = t.getTableHeader();
        h.setOpaque(true);
        h.setBackground(superficieAlt());
        h.setForeground(texto());
        h.setFont(fonte(Font.BOLD, 12.5f));
        h.setPreferredSize(new Dimension(0, 32));
        h.setDefaultRenderer(new DefaultTableCellRenderer()
        {   private static final long serialVersionUID = 1L;
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c)
            {   JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, foc, r, c);
                lbl.setOpaque(true);
                lbl.setBackground(superficieAlt());
                lbl.setForeground(texto());
                lbl.setFont(fonte(Font.BOLD, 12.5f));
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, borda()),
                        BorderFactory.createEmptyBorder(4, 8, 4, 8)));
                return lbl;
            }
        });
    }

    public static void estilizaCampo(JComponent c)
    {   c.setBackground(campoFundo());
        c.setForeground(texto());
        c.setFont(fonte(Font.PLAIN, 13f));
        if (c instanceof JTextField)
        {   ((JTextField) c).setCaretColor(texto());
            c.setBorder(bordaCampo());
        }
        else if (c instanceof JTextArea)
        {   ((JTextArea) c).setCaretColor(texto());
            c.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        }
    }

    public static JPanel cartao(String titulo)
    {   JPanel p = new JPanel();
        p.putClientProperty("vetcore.cartao", Boolean.TRUE);
        p.setBackground(superficie());
        p.setBorder(bordaCartao());
        if (titulo != null)
            p.setToolTipText(titulo);
        return p;
    }

    /** Percorre recursivamente uma arvore Swing aplicando o tema atual. */
    public static void aplicarNaArvore(Component root)
    {   if (root == null)
            return;
        if (root instanceof JComponent)
        {   JComponent jc = (JComponent) root;
            if (Boolean.TRUE.equals(jc.getClientProperty("vetcore.ignorarTema")))
                return;
            if (Boolean.TRUE.equals(jc.getClientProperty("vetcore.cartao")))
            {   jc.setBackground(superficie());
                jc.setBorder(bordaCartao());
            }
            else if (jc instanceof JPanel && jc.isOpaque())
            {   Object papel = jc.getClientProperty("vetcore.papel");
                if ("sidebar".equals(papel))
                    jc.setBackground(barraLateral());
                else if ("superficie".equals(papel))
                    jc.setBackground(superficie());
                else if ("alt".equals(papel))
                    jc.setBackground(superficieAlt());
                else
                    jc.setBackground(fundo());
            }
            else if (jc instanceof JButton)
                estilizaBotao((JButton) jc);
            else if (jc instanceof JLabel)
            {   Object tom = jc.getClientProperty("vetcore.tom");
                if ("suave".equals(tom))        jc.setForeground(textoSuave());
                else if ("sucesso".equals(tom)) jc.setForeground(sucesso());
                else if ("perigo".equals(tom))  jc.setForeground(perigo());
                else if ("aviso".equals(tom))   jc.setForeground(aviso());
                else if ("destaque".equals(tom)) jc.setForeground(primarioClaro());
                else if (!"fixo".equals(tom))   jc.setForeground(texto());
            }
            else if (jc instanceof JPasswordField || jc instanceof JTextField || jc instanceof JTextArea)
                estilizaCampo(jc);
            else if (jc instanceof JComboBox)
            {   jc.setBackground(campoFundo());
                jc.setForeground(texto());
                jc.setFont(fonte(Font.PLAIN, 13f));
            }
            else if (jc instanceof JCheckBox)
            {   jc.setOpaque(false);
                jc.setForeground(texto());
                jc.setFont(fonte(Font.PLAIN, 13f));
            }
            else if (jc instanceof JTable)
                estilizaTabela((JTable) jc);
            else if (jc instanceof JList)
            {   jc.setBackground(superficie());
                jc.setForeground(texto());
                ((JList<?>) jc).setSelectionBackground(selecaoFundo());
                ((JList<?>) jc).setSelectionForeground(selecaoTexto());
            }
            else if (jc instanceof JScrollPane)
            {   jc.setBackground(superficie());
                jc.setBorder(BorderFactory.createLineBorder(borda(), 1));
                JViewport vp = ((JScrollPane) jc).getViewport();
                if (vp != null)
                    vp.setBackground(superficie());
            }
            else if (jc instanceof JSplitPane)
                jc.setBackground(fundo());
            else if (jc instanceof JTabbedPane)
            {   jc.setBackground(superficie());
                jc.setForeground(texto());
            }
        }
        if (root instanceof Container)
            for (Component filho : ((Container) root).getComponents())
                aplicarNaArvore(filho);
        root.repaint();
    }
}

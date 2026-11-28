package com.vetcore.servidor;

import com.vetcore.comum.cripto.CryptoRSA;
import com.vetcore.servidor.bd.ConexaoBD;
import com.vetcore.servidor.bd.InicializadorBD;
import com.vetcore.servidor.gui.TelaServidor;
import com.vetcore.servidor.log.Auditoria;
import com.vetcore.servidor.rede.ServidorVetCore;
import java.io.File;
import java.util.Scanner;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ponto de entrada do SERVIDOR VetCore.
 *
 *   java -jar VetCore-Servidor.jar                 -> abre o painel Swing
 *   java -jar VetCore-Servidor.jar --console       -> sem janela (ex.: maquina virtual na nuvem)
 *   opcoes: --porta=5050  --pasta=C:\caminho\dados
 *
 * Arquivos criados na pasta de dados (padrao: pasta atual):
 *   config/servidor.txt        configuracao (arquivo texto)
 *   config/config.aes          chave AES que cifra a senha do banco
 *   config/servidor-rsa-*.key  par de chaves RSA do servidor (identidade)
 *   logs/auditoria-AAAA-MM-DD.txt
 */
public class ServidorApp
{
    public static void main(String[] args) throws Exception
    {   boolean console = false;
        String pastaDados = ".";
        Integer porta = null;
        for (String a : args)
        {   if (a.equals("--console"))              console = true;
            else if (a.startsWith("--pasta="))      pastaDados = a.substring(8);
            else if (a.startsWith("--porta="))      porta = Integer.parseInt(a.substring(8));
        }

        File base = new File(pastaDados).getAbsoluteFile();
        File pastaConfig = new File(base, "config");
        Auditoria.setPasta(new File(base, "logs"));
        Auditoria.carregarHoje();

        Configuracao config = new Configuracao(pastaConfig);
        config.carregar();
        if (porta != null)
            config.set("servidor.porta", String.valueOf(porta));
        if (!config.existe())
            config.salvar();                    // cria o arquivo com os valores padrao
        Idioma.setIdioma(config.get("idioma"));
        ConexaoBD.configurar(config);

        CryptoRSA rsa = new CryptoRSA();
        rsa.carregaOuGera(new File(pastaConfig, "servidor-rsa-publica.key"), new File(pastaConfig, "servidor-rsa-privada.key"));
        ServidorVetCore servidor = new ServidorVetCore(rsa);
        Auditoria.info("INICIO", "VetCore Servidor 2.0 | dados em " + base);

        if (console)
            modoConsole(servidor, config);
        else
            SwingUtilities.invokeLater(() ->
            {   try
                {   UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                }
                catch (Exception e)
                {   // segue com o visual padrao
                }
                TelaServidor tela = new TelaServidor(servidor, config);
                tela.setVisible(true);
                tela.iniciar();                 // ja tenta subir com a configuracao salva
            });
    }

    private static void modoConsole(ServidorVetCore servidor, Configuracao config) throws Exception
    {   String versao = ConexaoBD.testar();
        Auditoria.info("BANCO", versao);
        InicializadorBD.preparar(m -> Auditoria.info("BANCO", m));
        servidor.iniciar(config.getInt("servidor.porta", 5050));
        System.out.println("Servidor no ar. Digite 'sair' para encerrar.");
        Scanner in = new Scanner(System.in);
        boolean pediuSair = false;
        while (in.hasNextLine())
        {   String l = in.nextLine().trim();
            if (l.equalsIgnoreCase("sair"))
            {   pediuSair = true;
                break;
            }
            if (l.equalsIgnoreCase("clientes"))
                servidor.getClientes().forEach(c -> System.out.println("  " + c.getSessao().getOrigem() + "  " + c.getSessao().nomeUsuario()));
        }
        if (!pediuSair)                         // sem teclado (rodando como servico): fica no ar
            Thread.currentThread().join();
        servidor.parar();
        System.exit(0);
    }
}

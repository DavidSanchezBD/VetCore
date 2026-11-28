package com.vetcore.servidor.bd;

import com.vetcore.servidor.Configuracao;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Fabrica de conexoes JDBC com o MySQL (aula 10, requisito 3.6).
 * Os dados de acesso vem do arquivo de configuracao (nada de senha no codigo).
 * Cada operacao abre a sua conexao e fecha no try-with-resources, entao varias
 * threads de clientes podem usar o banco ao mesmo tempo sem dividir Connection.
 */
public final class ConexaoBD
{   private static volatile Configuracao config;

    private ConexaoBD() { }

    public static void configurar(Configuracao c)
    {   config = c;
    }

    public static Connection getConexao() throws SQLException
    {   if (config == null)
            throw new SQLException("Banco de dados nao configurado");
        return DriverManager.getConnection(config.getUrlJdbc(), config.get("db.usuario"), config.getSenhaBanco());
    }

    /** Testa a conexao e devolve a versao do MySQL. */
    public static String testar() throws SQLException
    {   try (Connection c = getConexao())
        {   return c.getMetaData().getDatabaseProductName() + " " + c.getMetaData().getDatabaseProductVersion();
        }
    }
}

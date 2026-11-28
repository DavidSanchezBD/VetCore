package com.vetcore.cliente.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vetcore.cliente.Exportador;
import com.vetcore.cliente.IdiomaCliente;
import com.vetcore.cliente.Preferencias;
import com.vetcore.cliente.rede.ConexaoServidor;
import com.vetcore.comum.Mensagem;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * "Ponte" entre a interface web e o servidor VetCore.
 *
 * O cliente Java sobe um mini servidor HTTP (com.sun.net.httpserver, que ja vem no JDK)
 * so no endereco 127.0.0.1: nenhum outro computador consegue acessar. O navegador
 * carrega a interface (React compilada, dentro do jar em /web) e conversa com esta
 * ponte; a ponte traduz cada pedido numa Mensagem e manda pelo socket cifrado.
 *
 *   navegador --HTTP local--> PonteHttp --socket RSA+AES--> servidor --JDBC--> MySQL
 *
 * Rotas:
 *   GET  /                    arquivos da interface
 *   GET  /api/estado          conexao, chave do servidor, sessao atual
 *   POST /api/conectar        conecta (host, porta)
 *   GET  /api/i18n?idioma=    traducoes (ResourceBundle -> JSON)
 *   GET  /api/eventos         Server-Sent Events: chat, avisos e mudancas em tempo real
 *   POST /api/cmd/{comando}   repassa o comando ao servidor
 *   POST /api/exportar        gera relatorio no servidor e grava o .txt aqui no cliente
 *   POST /api/abrirPasta      abre a pasta dos relatorios
 *
 * Seguranca da ponte: so escuta em 127.0.0.1; confere o cabecalho Host (contra DNS
 * rebinding) e exige o cabecalho X-VetCore nas rotas /api (um site malicioso aberto no
 * mesmo navegador nao consegue mandar esse cabecalho sem permissao CORS, que nao damos).
 */
public class PonteHttp
{   private final ConexaoServidor conexao;
    private final Preferencias prefs;
    private final List<LinkedBlockingQueue<String>> assinantes = new CopyOnWriteArrayList<>();
    private HttpServer http;
    private int porta;

    public PonteHttp(ConexaoServidor conexao, Preferencias prefs)
    {   this.conexao = conexao;
        this.prefs = prefs;
        conexao.aoReceberEvento(this::repassaEvento);
        conexao.aoMudarEstado(() -> publica("conexao", estado()));
    }

    /** Sobe na porta pedida; se estiver ocupada, tenta as 20 seguintes. */
    public void iniciar(int portaPreferida) throws IOException
    {   IOException ultimo = null;
        for (int p = portaPreferida; p < portaPreferida + 20; p++)
        {   try
            {   http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), p), 50);
                porta = p;
                break;
            }
            catch (BindException e)
            {   ultimo = e;
            }
        }
        if (http == null)
            throw ultimo;
        http.createContext("/", this::trata);
        http.setExecutor(Executors.newCachedThreadPool(r ->
        {   Thread t = new Thread(r, "vetcore-http");
            t.setDaemon(true);
            return t;
        }));
        http.start();
    }

    public void parar()
    {   if (http != null)
            http.stop(0);
    }

    public String getUrl()
    {   return "http://127.0.0.1:" + porta + "/";
    }

    // =====================================================================
    //  Roteamento
    // =====================================================================

    private void trata(HttpExchange ex) throws IOException
    {   try
        {   String host = ex.getRequestHeaders().getFirst("Host");
            if (host == null || !(host.equals("127.0.0.1:" + porta) || host.equals("localhost:" + porta)))
            {   responde(ex, 403, "text/plain", "Host nao permitido".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String caminho = ex.getRequestURI().getPath();
            if (!caminho.startsWith("/api/"))
            {   arquivoEstatico(ex, caminho);
                return;
            }
            if (!"1".equals(ex.getRequestHeaders().getFirst("X-VetCore")))
            {   responde(ex, 403, "text/plain", "Cabecalho X-VetCore ausente".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String metodo = ex.getRequestMethod();
            if (caminho.equals("/api/eventos") && metodo.equals("GET"))
                eventos(ex);
            else if (caminho.equals("/api/estado"))
                json(ex, estado());
            else if (caminho.equals("/api/i18n"))
                json(ex, traducoes(consulta(ex).getOrDefault("idioma", prefs.get("idioma"))));
            else if (!metodo.equals("POST"))
                responde(ex, 405, "text/plain", new byte[0]);
            else if (caminho.equals("/api/conectar"))
                json(ex, conectar(formulario(ex)));
            else if (caminho.equals("/api/preferencia"))
            {   Map<String, String> f = formulario(ex);
                if (f.containsKey("tema"))
                    prefs.set("tema", f.get("tema").equals("claro") ? "claro" : "escuro");
                json(ex, Map.of("ok", true));
            }
            else if (caminho.equals("/api/exportar"))
                json(ex, exportar(formulario(ex)));
            else if (caminho.equals("/api/abrirPasta"))
            {   Exportador.abrirPasta();
                json(ex, Map.of("ok", true));
            }
            else if (caminho.startsWith("/api/cmd/"))
                json(ex, comando(caminho.substring("/api/cmd/".length()), formulario(ex)));
            else
                responde(ex, 404, "text/plain", new byte[0]);
        }
        catch (IOException e)
        {   // navegador fechou a conexao no meio: nada a fazer
        }
        catch (RuntimeException e)
        {   json(ex, erro("erro.interno"));
        }
        finally
        {   ex.close();
        }
    }

    // =====================================================================
    //  API
    // =====================================================================

    private Map<String, Object> estado()
    {   Map<String, Object> m = new LinkedHashMap<>();
        m.put("conectado", conexao.estaConectado());
        m.put("host", conexao.getHost());
        m.put("porta", conexao.getPorta());
        m.put("impressaoDigital", conexao.getImpressaoDigital());
        m.put("cifra", "RSA-2048 (OAEP) + AES-128-CBC + CRC-8");
        m.put("erro", conexao.getUltimoErro());
        m.put("sessao", conexao.getSessao());
        m.put("idioma", prefs.get("idioma"));
        m.put("tema", prefs.get("tema"));
        m.put("idiomas", IdiomaCliente.lista());
        m.put("pastaRelatorios", Exportador.pasta().getAbsolutePath());
        m.put("versao", "2.0.0");
        return m;
    }

    private Map<String, Object> traducoes(String codigo)
    {   Locale l = IdiomaCliente.paraLocale(codigo);
        if (!l.toString().equals(prefs.get("idioma")))
        {   prefs.set("idioma", l.toString());
            IdiomaCliente.setIdioma(l);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codigo", l.toString());
        m.put("tag", l.toLanguageTag());
        m.put("textos", IdiomaCliente.tudo(l));
        return m;
    }

    private Map<String, Object> conectar(Map<String, String> f)
    {   String host = f.getOrDefault("host", prefs.get("servidor.host")).trim();
        int porta;
        try
        {   porta = Integer.parseInt(f.getOrDefault("porta", String.valueOf(prefs.getPorta())).trim());
        }
        catch (NumberFormatException e)
        {   return erro("erro.parametro");
        }
        try
        {   conexao.conectar(host, porta);
            prefs.set("servidor.host", host);
            prefs.set("servidor.porta", String.valueOf(porta));
            return Map.of("ok", true, "dados", estado());
        }
        catch (IOException e)
        {   return erro("erro.conectar|" + (e.getMessage() == null ? e.toString() : e.getMessage()));
        }
    }

    private Map<String, Object> comando(String cmd, Map<String, String> params)
    {   if (!cmd.matches("[a-zA-Z]+\\.[a-zA-Z]+"))
            return erro("erro.comandoDesconhecido");
        return resultado(conexao.requisitar(cmd, params));
    }

    private Map<String, Object> exportar(Map<String, String> params)
    {   Mensagem r = conexao.requisitar("relatorios.gerar", params);
        if (!r.isOk())
            return resultado(r);
        try
        {   Map<?, ?> d = (Map<?, ?>) r.getDados();
            File f = Exportador.gravar(String.valueOf(d.get("nomeArquivo")), (List<?>) d.get("linhas"));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("arquivo", f.getAbsolutePath());
            m.put("nome", f.getName());
            m.put("linhas", d.get("linhas"));
            return Map.of("ok", true, "dados", m);
        }
        catch (IOException | ClassCastException e)
        {   return erro("erro.exportar|" + e.getMessage());
        }
    }

    private static Map<String, Object> resultado(Mensagem r)
    {   Map<String, Object> m = new HashMap<>();
        m.put("ok", r.isOk());
        if (r.isOk())
            m.put("dados", r.getDados());
        else
            m.put("erro", r.getErro());
        return m;
    }

    private static Map<String, Object> erro(String chave)
    {   Map<String, Object> m = new HashMap<>();
        m.put("ok", false);
        m.put("erro", chave);
        return m;
    }

    // =====================================================================
    //  Eventos em tempo real (Server-Sent Events)
    // =====================================================================

    private void repassaEvento(Mensagem m)
    {   Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("tipo", m.getComando());
        ev.put("dados", m.getDados());
        publica("servidor", ev);
    }

    private void publica(String nome, Object dados)
    {   String quadro = "event: " + nome + "\ndata: " + Json.de(dados) + "\n\n";
        for (LinkedBlockingQueue<String> fila : assinantes)
            fila.offer(quadro);
    }

    /**
     * Cada aba do navegador aberta em /api/eventos ganha uma fila; esta thread do
     * servidor HTTP fica escrevendo o que chega na fila ate o navegador fechar.
     */
    private void eventos(HttpExchange ex) throws IOException
    {   ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.sendResponseHeaders(200, 0);
        LinkedBlockingQueue<String> fila = new LinkedBlockingQueue<>();
        assinantes.add(fila);
        OutputStream out = ex.getResponseBody();
        try
        {   out.write(("event: conexao\ndata: " + Json.de(estado()) + "\n\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
            while (true)
            {   String q = fila.poll(15, TimeUnit.SECONDS);
                out.write((q == null ? ": ping\n\n" : q).getBytes(StandardCharsets.UTF_8));   // ping mantem viva
                out.flush();
            }
        }
        catch (InterruptedException e)
        {   Thread.currentThread().interrupt();
        }
        catch (IOException e)
        {   // aba fechada
        }
        finally
        {   assinantes.remove(fila);
        }
    }

    // =====================================================================
    //  Arquivos da interface (React compilada) dentro do jar
    // =====================================================================

    private void arquivoEstatico(HttpExchange ex, String caminho) throws IOException
    {   if (caminho.equals("/") || caminho.isEmpty() || !caminho.contains("."))
            caminho = "/index.html";                     // rotas da SPA caem no index
        if (caminho.contains(".."))
        {   responde(ex, 400, "text/plain", new byte[0]);
            return;
        }
        try (InputStream in = PonteHttp.class.getResourceAsStream("/web" + caminho))
        {   if (in == null)
            {   responde(ex, 404, "text/plain", ("Nao encontrado: " + caminho).getBytes(StandardCharsets.UTF_8));
                return;
            }
            byte[] dados = in.readAllBytes();
            ex.getResponseHeaders().set("Cache-Control", caminho.startsWith("/assets/") ? "max-age=31536000, immutable" : "no-cache");
            ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            ex.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; font-src 'self' data:; connect-src 'self'");
            responde(ex, 200, tipo(caminho), dados);
        }
    }

    private static String tipo(String c)
    {   String e = c.substring(c.lastIndexOf('.') + 1).toLowerCase();
        switch (e)
        {   case "html":  return "text/html; charset=utf-8";
            case "js":    return "text/javascript; charset=utf-8";
            case "css":   return "text/css; charset=utf-8";
            case "svg":   return "image/svg+xml";
            case "png":   return "image/png";
            case "ico":   return "image/x-icon";
            case "woff2": return "font/woff2";
            case "woff":  return "font/woff";
            case "json":  return "application/json";
            default:      return "application/octet-stream";
        }
    }

    // =====================================================================
    //  Auxiliares HTTP
    // =====================================================================

    private static void json(HttpExchange ex, Object o) throws IOException
    {   ex.getResponseHeaders().set("Cache-Control", "no-store");
        responde(ex, 200, "application/json; charset=utf-8", Json.de(o).getBytes(StandardCharsets.UTF_8));
    }

    private static void responde(HttpExchange ex, int status, String tipo, byte[] corpo) throws IOException
    {   ex.getResponseHeaders().set("Content-Type", tipo);
        ex.sendResponseHeaders(status, corpo.length == 0 ? -1 : corpo.length);
        if (corpo.length > 0)
            try (OutputStream out = ex.getResponseBody())
            {   out.write(corpo);
            }
    }

    private static Map<String, String> formulario(HttpExchange ex) throws IOException
    {   ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (InputStream in = ex.getRequestBody())
        {   byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0)
            {   buf.write(b, 0, n);
                if (buf.size() > 2_000_000)
                    throw new IOException("Corpo grande demais");
            }
        }
        return decodifica(buf.toString(StandardCharsets.UTF_8));
    }

    private static Map<String, String> consulta(HttpExchange ex)
    {   String q = ex.getRequestURI().getRawQuery();
        return q == null ? new HashMap<>() : decodifica(q);
    }

    /** Decodifica "a=1&b=texto%20com%20espaco" (application/x-www-form-urlencoded). */
    static Map<String, String> decodifica(String s)
    {   Map<String, String> m = new HashMap<>();
        if (s == null || s.isEmpty())
            return m;
        for (String par : s.split("&"))
        {   int i = par.indexOf('=');
            String k = i < 0 ? par : par.substring(0, i);
            String v = i < 0 ? "" : par.substring(i + 1);
            m.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return m;
    }
}

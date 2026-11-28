package com.vetcore.comum;

/**
 * Constantes do protocolo VetCore (cliente <-> servidor).
 *
 * Handshake (texto puro, uma linha cada):
 *   servidor -> "VETCORE/2 RSA &lt;chave publica RSA em Base64&gt;"
 *   cliente  -> "AES &lt;chave AES de sessao cifrada com a chave publica, em Base64&gt;"
 * Depois disso toda linha e um quadro cifrado (ver CanalSeguro).
 */
public final class Protocolo
{   private Protocolo() { }

    public static final String VERSAO = "VETCORE/2";
    public static final int PORTA_PADRAO = 5050;

    // Eventos que o servidor empurra para os clientes
    public static final String EV_BEMVINDO   = "bemvindo";
    public static final String EV_CHAT       = "chat";
    public static final String EV_AVISO      = "aviso";
    public static final String EV_DADOS      = "dados";      // alguma tabela mudou -> recarregar
    public static final String EV_PRESENCA   = "presenca";   // lista de usuarios online mudou
    public static final String EV_DESCONECTAR = "desconectar";
}

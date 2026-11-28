package com.vetcore.servidor.servico;

/**
 * Erro de regra de negocio. A mensagem e uma CHAVE de traducao (ex.: "erro.cpf.invalido"),
 * que o cliente traduz para o idioma escolhido pelo usuario.
 */
public class ErroNegocio extends RuntimeException
{   private static final long serialVersionUID = 1L;

    public ErroNegocio(String chave)
    {   super(chave);
    }
}

package br.com.nviva.util;

import java.util.Map;

/** Funções de apoio para tratar os textos recebidos dos formulários. */
public final class Texto {

    private Texto() {
    }

    /** Converte para texto, remove espaços das pontas e corta no tamanho máximo. */
    public static String limpar(Object valor, int maximo) {
        String texto = valor == null ? "" : String.valueOf(valor).trim();
        return texto.length() > maximo ? texto.substring(0, maximo) : texto;
    }

    /** Lê um campo do formulário (JSON) já limpo. */
    public static String campo(Map<String, Object> dados, String nome, int maximo) {
        return limpar(dados == null ? null : dados.get(nome), maximo);
    }
}

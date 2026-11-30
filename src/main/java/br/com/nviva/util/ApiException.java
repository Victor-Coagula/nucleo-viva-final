package br.com.nviva.util;

/** Erro com código HTTP e mensagem que aparece para o usuário no site. */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}

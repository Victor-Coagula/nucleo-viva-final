package br.com.nviva.seguranca;

import java.io.Serializable;

/** Usuário administrativo ou professor que está logado. Fica guardado na sessão. */
public record UsuarioSessao(long id, String username, String role) implements Serializable {

    public boolean isAdmin() {
        return "admin".equals(role);
    }
}

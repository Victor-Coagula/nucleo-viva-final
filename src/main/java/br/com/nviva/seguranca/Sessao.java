package br.com.nviva.seguranca;

import br.com.nviva.util.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Verifica quem está logado na Área Administrativa. */
public final class Sessao {

    public static final String CHAVE_USUARIO = "usuario";

    private Sessao() {
    }

    /** Retorna o usuário logado ou null. */
    public static UsuarioSessao usuario(HttpServletRequest req) {
        HttpSession sessao = req.getSession(false);
        if (sessao == null) {
            return null;
        }
        Object u = sessao.getAttribute(CHAVE_USUARIO);
        return u instanceof UsuarioSessao usuario ? usuario : null;
    }

    /** Exige que alguém esteja logado (professor ou administrador). */
    public static UsuarioSessao exigirLogin(HttpServletRequest req) {
        UsuarioSessao u = usuario(req);
        if (u == null) {
            throw new ApiException(401, "Faça login para continuar.");
        }
        return u;
    }

    /** Exige que o usuário logado seja administrador. */
    public static UsuarioSessao exigirAdmin(HttpServletRequest req) {
        UsuarioSessao u = exigirLogin(req);
        if (!u.isAdmin()) {
            throw new ApiException(403, "Esta ação exige acesso administrativo.");
        }
        return u;
    }
}

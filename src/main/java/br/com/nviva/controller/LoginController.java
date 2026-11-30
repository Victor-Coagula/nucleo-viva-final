package br.com.nviva.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.nviva.seguranca.LimiteDeLogin;
import br.com.nviva.seguranca.Sessao;
import br.com.nviva.seguranca.UsuarioSessao;
import br.com.nviva.util.ApiException;
import br.com.nviva.util.Texto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Entrar, sair, saber quem está logado e trocar a própria senha. */
@RestController
@RequestMapping("/api")
public class LoginController {

    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder codificador;
    private final LimiteDeLogin limite;

    public LoginController(JdbcTemplate jdbc, BCryptPasswordEncoder codificador, LimiteDeLogin limite) {
        this.jdbc = jdbc;
        this.codificador = codificador;
        this.limite = limite;
    }

    /** POST /api/login — entrar na Área Administrativa. */
    @PostMapping("/login")
    public Map<String, Object> entrar(@RequestBody(required = false) Map<String, Object> dados, HttpServletRequest req) {
        limite.registrarTentativa(req.getRemoteAddr());
        String usuario = Texto.campo(dados, "username", 80);
        String senha = dados == null || dados.get("password") == null ? "" : String.valueOf(dados.get("password"));

        List<Map<String, Object>> linhas = jdbc.queryForList("SELECT * FROM users WHERE username=?", usuario);
        if (linhas.isEmpty() || !codificador.matches(senha, String.valueOf(linhas.get(0).get("password_hash")))) {
            throw new ApiException(401, "Usuário ou senha incorretos.");
        }
        Map<String, Object> u = linhas.get(0);

        // Cria uma sessão nova a cada login (proteção contra roubo de sessão)
        HttpSession antiga = req.getSession(false);
        if (antiga != null) {
            antiga.invalidate();
        }
        HttpSession nova = req.getSession(true);
        nova.setAttribute(Sessao.CHAVE_USUARIO, new UsuarioSessao(
            ((Number) u.get("id")).longValue(), String.valueOf(u.get("username")), String.valueOf(u.get("role"))));

        return Map.of("ok", true, "username", u.get("username"));
    }

    /** POST /api/logout — sair. */
    @PostMapping("/logout")
    public Map<String, Object> sair(HttpServletRequest req) {
        Sessao.exigirLogin(req);
        HttpSession sessao = req.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
        return Map.of("ok", true);
    }

    /** GET /api/me — informa se há alguém logado. */
    @GetMapping("/me")
    public Map<String, Object> quemSouEu(HttpServletRequest req) {
        UsuarioSessao u = Sessao.usuario(req);
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("loggedIn", u != null);
        resposta.put("username", u == null ? "" : u.username());
        resposta.put("role", u == null ? "" : u.role());
        return resposta;
    }

    /** POST /api/change-password — trocar a própria senha. */
    @PostMapping("/change-password")
    public Map<String, Object> trocarSenha(@RequestBody(required = false) Map<String, Object> dados, HttpServletRequest req) {
        UsuarioSessao logado = Sessao.exigirLogin(req);
        String atual = dados == null || dados.get("currentPassword") == null ? "" : String.valueOf(dados.get("currentPassword"));
        String nova = dados == null || dados.get("newPassword") == null ? "" : String.valueOf(dados.get("newPassword"));
        if (nova.length() < 12) {
            throw new ApiException(400, "A nova senha precisa ter pelo menos 12 caracteres.");
        }
        String hash = jdbc.queryForObject("SELECT password_hash FROM users WHERE id=?", String.class, logado.id());
        if (!codificador.matches(atual, hash)) {
            throw new ApiException(400, "Senha atual incorreta.");
        }
        jdbc.update("UPDATE users SET password_hash=? WHERE id=?", codificador.encode(nova), logado.id());
        return Map.of("ok", true);
    }
}

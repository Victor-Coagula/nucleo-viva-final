package br.com.nviva.controller;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.nviva.seguranca.Sessao;
import br.com.nviva.seguranca.UsuarioSessao;
import br.com.nviva.util.ApiException;
import br.com.nviva.util.Texto;
import jakarta.servlet.http.HttpServletRequest;

/** Acessos da área administrativa (somente administradores). */
@RestController
@RequestMapping("/api/users")
public class UsuarioController {

    private static final Pattern NOME_VALIDO = Pattern.compile("^[a-zA-Z0-9._-]{3,80}$");

    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder codificador;

    public UsuarioController(JdbcTemplate jdbc, BCryptPasswordEncoder codificador) {
        this.jdbc = jdbc;
        this.codificador = codificador;
    }

    /** GET /api/users — lista os acessos (sem senhas). */
    @GetMapping
    public List<Map<String, Object>> listar(HttpServletRequest req) {
        Sessao.exigirAdmin(req);
        return jdbc.queryForList("SELECT id,username,role FROM users ORDER BY id");
    }

    /** POST /api/users — cria um acesso administrativo ou de administrador. */
    @PostMapping
    public Map<String, Object> criar(@RequestBody(required = false) Map<String, Object> d, HttpServletRequest req) {
        Sessao.exigirAdmin(req);
        String usuario = Texto.campo(d, "username", 80);
        String senha = d == null || d.get("password") == null ? "" : String.valueOf(d.get("password"));
        String tipo = "admin".equals(Texto.campo(d, "role", 20)) ? "admin" : "teacher";
        if (!NOME_VALIDO.matcher(usuario).matches()) {
            throw new ApiException(400, "Usuário: use 3 a 80 caracteres (letras, números, ponto, hífen ou sublinhado).");
        }
        if (senha.length() < 12) {
            throw new ApiException(400, "A senha precisa ter pelo menos 12 caracteres.");
        }
        Integer existentes = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username=?", Integer.class, usuario);
        if (existentes != null && existentes > 0) {
            throw new ApiException(409, "Este usuário já existe.");
        }
        jdbc.update("INSERT INTO users(username,password_hash,role) VALUES(?,?,?)",
            usuario, codificador.encode(senha), tipo);
        return Map.of("ok", true);
    }

    /** DELETE /api/users/{id} — exclui um acesso. */
    @DeleteMapping("/{id}")
    public Map<String, Object> excluir(@PathVariable long id, HttpServletRequest req) {
        UsuarioSessao logado = Sessao.exigirAdmin(req);
        if (id == logado.id()) {
            throw new ApiException(400, "Você não pode excluir a própria conta.");
        }
        List<String> tipos = jdbc.queryForList("SELECT role FROM users WHERE id=?", String.class, id);
        if (tipos.isEmpty()) {
            throw new ApiException(404, "Usuário não encontrado.");
        }
        if ("admin".equals(tipos.get(0))) {
            Integer admins = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='admin'", Integer.class);
            if (admins != null && admins <= 1) {
                throw new ApiException(400, "Mantenha pelo menos um administrador.");
            }
        }
        jdbc.update("DELETE FROM users WHERE id=?", id);
        return Map.of("ok", true);
    }
}

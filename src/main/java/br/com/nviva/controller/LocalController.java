package br.com.nviva.controller;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.nviva.seguranca.Sessao;
import br.com.nviva.util.ApiException;
import br.com.nviva.util.Texto;
import jakarta.servlet.http.HttpServletRequest;

/** Locais de atividades (seção "Onde Estamos"). */
@RestController
@RequestMapping("/api/locations")
public class LocalController {

    private final JdbcTemplate jdbc;

    public LocalController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** POST /api/locations — cadastra um local. */
    @PostMapping
    public Map<String, Object> cadastrar(@RequestBody(required = false) Map<String, Object> d, HttpServletRequest req) {
        Sessao.exigirLogin(req);
        String nome = Texto.campo(d, "name", 160);
        if (nome.isEmpty()) {
            throw new ApiException(400, "Informe o nome do local.");
        }
        jdbc.update("INSERT INTO locations(name,address,city,phone,instagram,notes) VALUES(?,?,?,?,?,?)",
            nome, Texto.campo(d, "address", 300), Texto.campo(d, "city", 120), Texto.campo(d, "phone", 80),
            Texto.campo(d, "instagram", 200), Texto.campo(d, "notes", 1000));
        return Map.of("ok", true);
    }

    /** PUT /api/locations/{id} — altera um local. */
    @PutMapping("/{id}")
    public Map<String, Object> alterar(@PathVariable long id, @RequestBody(required = false) Map<String, Object> d,
                                       HttpServletRequest req) {
        Sessao.exigirLogin(req);
        jdbc.update("UPDATE locations SET name=?,address=?,city=?,phone=?,instagram=?,notes=? WHERE id=?",
            Texto.campo(d, "name", 160), Texto.campo(d, "address", 300), Texto.campo(d, "city", 120),
            Texto.campo(d, "phone", 80), Texto.campo(d, "instagram", 200), Texto.campo(d, "notes", 1000), id);
        return Map.of("ok", true);
    }

    /** DELETE /api/locations/{id} — exclui um local. */
    @DeleteMapping("/{id}")
    public Map<String, Object> excluir(@PathVariable long id, HttpServletRequest req) {
        Sessao.exigirLogin(req);
        jdbc.update("DELETE FROM locations WHERE id=?", id);
        return Map.of("ok", true);
    }
}

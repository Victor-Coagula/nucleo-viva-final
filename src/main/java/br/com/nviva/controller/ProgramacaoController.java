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

/**
 * Programação dos 6 programas: Copa Revelando Talentos, Copa da Amizade, Festival da Alegria,
 * Brincando no Parque, De Férias no Clube e Rua da Gente.
 * (No banco, o campo "festival" guarda o nome do programa.)
 */
@RestController
@RequestMapping("/api/events")
public class ProgramacaoController {

    private final JdbcTemplate jdbc;

    public ProgramacaoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** POST /api/events — cadastra uma atividade. */
    @PostMapping
    public Map<String, Object> cadastrar(@RequestBody(required = false) Map<String, Object> d, HttpServletRequest req) {
        Sessao.exigirLogin(req);
        String programa = Texto.campo(d, "festival", 120);
        String titulo = Texto.campo(d, "title", 160);
        if (programa.isEmpty() || titulo.isEmpty()) {
            throw new ApiException(400, "Programa e título são obrigatórios.");
        }
        jdbc.update("INSERT INTO events(festival,title,date,time,location,description,image) VALUES(?,?,?,?,?,?,?)",
            programa, titulo, Texto.campo(d, "date", 30), Texto.campo(d, "time", 30),
            Texto.campo(d, "location", 250), Texto.campo(d, "description", 3000), Texto.campo(d, "image", 500));
        return Map.of("ok", true);
    }

    /** PUT /api/events/{id} — altera uma atividade. */
    @PutMapping("/{id}")
    public Map<String, Object> alterar(@PathVariable long id, @RequestBody(required = false) Map<String, Object> d,
                                       HttpServletRequest req) {
        Sessao.exigirLogin(req);
        jdbc.update("UPDATE events SET festival=?,title=?,date=?,time=?,location=?,description=?,image=? WHERE id=?",
            Texto.campo(d, "festival", 120), Texto.campo(d, "title", 160), Texto.campo(d, "date", 30),
            Texto.campo(d, "time", 30), Texto.campo(d, "location", 250), Texto.campo(d, "description", 3000),
            Texto.campo(d, "image", 500), id);
        return Map.of("ok", true);
    }

    /** DELETE /api/events/{id} — exclui uma atividade. */
    @DeleteMapping("/{id}")
    public Map<String, Object> excluir(@PathVariable long id, HttpServletRequest req) {
        Sessao.exigirLogin(req);
        jdbc.update("DELETE FROM events WHERE id=?", id);
        return Map.of("ok", true);
    }
}

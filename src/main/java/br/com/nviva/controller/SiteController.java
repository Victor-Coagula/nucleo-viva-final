package br.com.nviva.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.nviva.config.BancoDeDados;
import br.com.nviva.seguranca.Sessao;
import br.com.nviva.util.Texto;
import jakarta.servlet.http.HttpServletRequest;

/** Dados públicos do site e edição dos textos institucionais. */
@RestController
@RequestMapping("/api")
public class SiteController {

    /** Campos que podem ser editados na aba "Dados do site". */
    private static final List<String> CAMPOS_EDITAVEIS =
        List.of("organization", "subtitle", "slogan", "about", "email", "phone", "instagram", "website");

    private final JdbcTemplate jdbc;
    private final BancoDeDados banco;
    private final TransactionTemplate transacao;

    public SiteController(JdbcTemplate jdbc, BancoDeDados banco, TransactionTemplate transacao) {
        this.jdbc = jdbc;
        this.banco = banco;
        this.transacao = transacao;
    }

    /** GET /api/site — tudo que aparece no site: textos, programação, locais e fotos. */
    @GetMapping("/site")
    public Map<String, Object> site() {
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("content", banco.conteudo());
        resposta.put("events", jdbc.queryForList("SELECT * FROM events ORDER BY date,id"));
        resposta.put("locations", jdbc.queryForList("SELECT * FROM locations ORDER BY name"));
        resposta.put("photos", jdbc.queryForList("SELECT * FROM photos ORDER BY id DESC"));
        return resposta;
    }

    /** PUT /api/content — salva os textos (nome, frase, contatos...). */
    @PutMapping("/content")
    public Map<String, Object> salvarConteudo(@RequestBody(required = false) Map<String, Object> dados,
                                              HttpServletRequest req) {
        Sessao.exigirLogin(req);
        if (dados != null) {
            transacao.executeWithoutResult(status -> {
                for (String campo : CAMPOS_EDITAVEIS) {
                    if (dados.containsKey(campo)) {
                        jdbc.update("INSERT INTO content(key,value) VALUES(?,?) "
                            + "ON CONFLICT(key) DO UPDATE SET value=excluded.value",
                            campo, Texto.campo(dados, campo, 5000));
                    }
                }
            });
        }
        return Map.of("ok", true, "content", banco.conteudo());
    }
}

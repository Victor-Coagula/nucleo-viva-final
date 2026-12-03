package br.com.nviva.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class BancoDeDadosTest {

    private static final String SENHA_INICIAL = "senha-inicial-com-12";
    private static final String SENHA_RESET = "senha-reset-nova-com-12";
    private static final String SENHA_TROCADA = "senha-trocada-com-12";

    @TempDir
    Path pastaTemporaria;

    @Test
    void resetAlteraSenhaExistenteDoAdministrador() {
        BancoDeDados inicial = banco("nviva.sqlite", SENHA_INICIAL, "");
        inicial.iniciar();

        BancoDeDados reset = banco("nviva.sqlite", "", SENHA_RESET);
        reset.iniciar();

        JdbcTemplate jdbc = jdbc("nviva.sqlite");
        String hash = jdbc.queryForObject(
            "SELECT password_hash FROM users WHERE username='admin'", String.class);
        BCryptPasswordEncoder codificador = codificador();

        assertFalse(codificador.matches(SENHA_INICIAL, hash));
        assertTrue(codificador.matches(SENHA_RESET, hash));
    }

    @Test
    void mesmoResetNaoSubstituiSenhaTrocadaDepois() {
        BancoDeDados banco = banco("nviva.sqlite", SENHA_INICIAL, SENHA_RESET);
        banco.iniciar();

        JdbcTemplate jdbc = jdbc("nviva.sqlite");
        jdbc.update("UPDATE users SET password_hash=? WHERE username='admin'",
            codificador().encode(SENHA_TROCADA));

        banco.iniciar();

        String hash = jdbc.queryForObject(
            "SELECT password_hash FROM users WHERE username='admin'", String.class);
        assertTrue(codificador().matches(SENHA_TROCADA, hash));
    }

    @Test
    void bancoNovoTemEmailDeContatoESemSite() {
        banco("nviva.sqlite", SENHA_INICIAL, "").iniciar();

        assertEquals("felipe.ccarvalho@hotmail.com", conteudo("email"));
        assertEquals("", conteudo("website"));
    }

    @Test
    void bancoAntigoPerdeSiteAntigoEGanhaEmail() {
        BancoDeDados banco = banco("nviva.sqlite", SENHA_INICIAL, "");
        banco.iniciar();
        JdbcTemplate jdbc = jdbc("nviva.sqlite");
        jdbc.update("UPDATE content SET value='https://www.nviva.com.br' WHERE key='website'");
        jdbc.update("UPDATE content SET value='' WHERE key='email'");

        banco.iniciar();

        assertEquals("felipe.ccarvalho@hotmail.com", conteudo("email"));
        assertEquals("", conteudo("website"));
    }

    @Test
    void contatosAlteradosPeloPainelSaoMantidos() {
        BancoDeDados banco = banco("nviva.sqlite", SENHA_INICIAL, "");
        banco.iniciar();
        JdbcTemplate jdbc = jdbc("nviva.sqlite");
        jdbc.update("UPDATE content SET value='https://outro.example' WHERE key='website'");
        jdbc.update("UPDATE content SET value='outro@example.com' WHERE key='email'");

        banco.iniciar();

        assertEquals("outro@example.com", conteudo("email"));
        assertEquals("https://outro.example", conteudo("website"));
    }

    private String conteudo(String chave) {
        return jdbc("nviva.sqlite").queryForObject("SELECT value FROM content WHERE key=?", String.class, chave);
    }

    private BancoDeDados banco(String nomeArquivo, String senhaInicial, String senhaReset) {
        return new BancoDeDados(jdbc(nomeArquivo), codificador(), "admin", senhaInicial, senhaReset);
    }

    private JdbcTemplate jdbc(String nomeArquivo) {
        String caminho = pastaTemporaria.resolve(nomeArquivo).toAbsolutePath().toString().replace('\\', '/');
        return new JdbcTemplate(new DriverManagerDataSource("jdbc:sqlite:" + caminho));
    }

    private BCryptPasswordEncoder codificador() {
        return new BCryptPasswordEncoder(4);
    }
}

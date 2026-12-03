package br.com.nviva.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Cria as tabelas do banco (data/nviva.sqlite), o administrador inicial
 * e os textos padrão do site. Roda uma vez sempre que o site inicia.
 */
@Component
public class BancoDeDados {

    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder codificador;
    private final String adminUsuario;
    private final String adminSenha;
    private final String adminSenhaReset;

    public BancoDeDados(JdbcTemplate jdbc, BCryptPasswordEncoder codificador,
                        @Value("${app.admin.user:admin}") String adminUsuario,
                        @Value("${app.admin.password:}") String adminSenha,
                        @Value("${app.admin.reset-password:}") String adminSenhaReset) {
        this.jdbc = jdbc;
        this.codificador = codificador;
        this.adminUsuario = adminUsuario;
        this.adminSenha = adminSenha;
        this.adminSenhaReset = adminSenhaReset;
    }

    private static final String EMAIL_DE_CONTATO = "felipe.ccarvalho@hotmail.com";
    private static final String SITE_ANTIGO = "https://www.nviva.com.br";

    @PostConstruct
    public void iniciar() {
        validarSenhaDeReset();
        jdbc.execute("PRAGMA journal_mode=WAL");
        criarTabelas();
        criarAdministradorInicial();
        aplicarResetDeSenhaUmaVez();
        criarTextosPadrao();
    }

    private void criarTabelas() {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS users (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              username TEXT UNIQUE NOT NULL,
              password_hash TEXT NOT NULL,
              role TEXT NOT NULL DEFAULT 'admin'
            )""");
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS admin_password_resets (
              username TEXT PRIMARY KEY,
              reset_hash TEXT NOT NULL
            )""");
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS content (
              key TEXT PRIMARY KEY,
              value TEXT NOT NULL
            )""");
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS events (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              festival TEXT NOT NULL,
              title TEXT NOT NULL,
              date TEXT DEFAULT '',
              time TEXT DEFAULT '',
              location TEXT DEFAULT '',
              description TEXT DEFAULT '',
              image TEXT DEFAULT ''
            )""");
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS locations (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              name TEXT NOT NULL,
              address TEXT DEFAULT '',
              city TEXT DEFAULT '',
              phone TEXT DEFAULT '',
              instagram TEXT DEFAULT '',
              notes TEXT DEFAULT ''
            )""");
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS photos (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              title TEXT DEFAULT '',
              image TEXT NOT NULL,
              category TEXT DEFAULT 'Galeria',
              created_at TEXT DEFAULT CURRENT_TIMESTAMP
            )""");
    }

    private void criarAdministradorInicial() {
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        if (total != null && total > 0) {
            return;
        }
        String senhaInicial = adminSenha == null || adminSenha.isBlank() ? adminSenhaReset : adminSenha;
        if (senhaInicial == null || senhaInicial.isBlank()) {
            throw new IllegalStateException(
                "Defina app.admin.password ou use APP_ADMIN_RESET_PASSWORD para criar o administrador inicial.");
        }
        String usuario = (adminUsuario == null || adminUsuario.isBlank()) ? "admin" : adminUsuario.trim();
        jdbc.update("INSERT INTO users(username,password_hash,role) VALUES(?,?,?)",
            usuario, codificador.encode(senhaInicial), "admin");
    }

    private void validarSenhaDeReset() {
        if (adminSenhaReset != null && !adminSenhaReset.isBlank() && adminSenhaReset.length() < 12) {
            throw new IllegalStateException("APP_ADMIN_RESET_PASSWORD precisa ter pelo menos 12 caracteres.");
        }
    }

    private void aplicarResetDeSenhaUmaVez() {
        if (adminSenhaReset == null || adminSenhaReset.isBlank()) {
            return;
        }

        String usuario = (adminUsuario == null || adminUsuario.isBlank()) ? "admin" : adminUsuario.trim();
        List<String> hashesAplicados = jdbc.queryForList(
            "SELECT reset_hash FROM admin_password_resets WHERE username=?", String.class, usuario);
        if (hashesAplicados.stream().anyMatch(hash -> codificador.matches(adminSenhaReset, hash))) {
            return;
        }

        String hash = codificador.encode(adminSenhaReset);
        int atualizados = jdbc.update("UPDATE users SET password_hash=? WHERE username=?", hash, usuario);
        if (atualizados == 0) {
            Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
            if (total != null && total > 0) {
                throw new IllegalStateException("O usuário configurado em APP_ADMIN_USER não existe no banco.");
            }
            jdbc.update("INSERT INTO users(username,password_hash,role) VALUES(?,?,?)", usuario, hash, "admin");
        }
        jdbc.update("INSERT OR REPLACE INTO admin_password_resets(username,reset_hash) VALUES(?,?)", usuario, hash);
    }

    /** Textos que aparecem no site até serem alterados pelo painel. */
    private void criarTextosPadrao() {
        Map<String, String> padrao = new LinkedHashMap<>();
        padrao.put("organization", "Núcleo Viva");
        padrao.put("subtitle", "Esporte, lazer e convivência");
        padrao.put("slogan", "Revelando talentos, celebrando a amizade e levando alegria para a rua da gente.");
        padrao.put("about", "O Núcleo Viva promove atividades esportivas, recreativas e de convivência para crianças, "
            + "jovens e famílias. Atualize este texto pelo painel administrativo.");
        padrao.put("email", EMAIL_DE_CONTATO);
        padrao.put("phone", "");
        padrao.put("instagram", "");
        padrao.put("website", "");
        padrao.forEach((chave, valor) ->
            jdbc.update("INSERT OR IGNORE INTO content(key,value) VALUES(?,?)", chave, valor));
        atualizarContatosAntigos();
    }

    /**
     * Ajusta bancos criados antes da troca dos contatos padrão: tira o endereço
     * antigo do site e preenche o e-mail quando ele ainda está vazio.
     * Valores alterados pelo painel administrativo não são tocados.
     */
    private void atualizarContatosAntigos() {
        jdbc.update("UPDATE content SET value='' WHERE key='website' AND value=?", SITE_ANTIGO);
        jdbc.update("UPDATE content SET value=? WHERE key='email' AND value=''", EMAIL_DE_CONTATO);
    }

    /** Todos os textos do site (nome, frase, contatos...). */
    public Map<String, String> conteudo() {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (Map<String, Object> linha : jdbc.queryForList("SELECT key,value FROM content")) {
            mapa.put(String.valueOf(linha.get("key")), String.valueOf(linha.get("value")));
        }
        return mapa;
    }
}

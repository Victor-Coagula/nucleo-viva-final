package br.com.nviva.config;

import java.util.LinkedHashMap;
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

    @Value("${app.admin.user:admin}")
    private String adminUsuario;

    @Value("${app.admin.password:}")
    private String adminSenha;

    public BancoDeDados(JdbcTemplate jdbc, BCryptPasswordEncoder codificador) {
        this.jdbc = jdbc;
        this.codificador = codificador;
    }

    @PostConstruct
    public void iniciar() {
        jdbc.execute("PRAGMA journal_mode=WAL");
        criarTabelas();
        criarAdministradorInicial();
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
        if (adminSenha == null || adminSenha.isBlank()) {
            throw new IllegalStateException(
                "Defina app.admin.password no arquivo config/application.properties antes de iniciar o site.");
        }
        String usuario = (adminUsuario == null || adminUsuario.isBlank()) ? "admin" : adminUsuario.trim();
        jdbc.update("INSERT INTO users(username,password_hash,role) VALUES(?,?,?)",
            usuario, codificador.encode(adminSenha), "admin");
    }

    /** Textos que aparecem no site até serem alterados pelo painel. */
    private void criarTextosPadrao() {
        Map<String, String> padrao = new LinkedHashMap<>();
        padrao.put("organization", "Núcleo Viva");
        padrao.put("subtitle", "Esporte, lazer e convivência");
        padrao.put("slogan", "Revelando talentos, celebrando a amizade e levando alegria para a rua da gente.");
        padrao.put("about", "O Núcleo Viva promove atividades esportivas, recreativas e de convivência para crianças, "
            + "jovens e famílias. Atualize este texto pelo painel administrativo.");
        padrao.put("email", "");
        padrao.put("phone", "");
        padrao.put("instagram", "");
        padrao.put("website", "https://www.nviva.com.br");
        padrao.forEach((chave, valor) ->
            jdbc.update("INSERT OR IGNORE INTO content(key,value) VALUES(?,?)", chave, valor));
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

package br.com.nviva.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.com.nviva.NucleoVivaApplication;
import br.com.nviva.seguranca.Sessao;
import br.com.nviva.util.ApiException;
import br.com.nviva.util.Texto;
import jakarta.servlet.http.HttpServletRequest;

/** Envio de imagens e galeria de fotos. */
@RestController
@RequestMapping("/api")
public class FotoController {

    private static final Logger LOG = LoggerFactory.getLogger(FotoController.class);

    /** Formatos aceitos e a extensão usada ao salvar. */
    private static final Map<String, String> FORMATOS = Map.of(
        "image/jpeg", ".jpg",
        "image/png", ".png",
        "image/webp", ".webp",
        "image/gif", ".gif");

    private final JdbcTemplate jdbc;
    private final SecureRandom aleatorio = new SecureRandom();

    public FotoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** POST /api/upload — salva a imagem na pasta uploads/ e devolve o endereço dela. */
    @PostMapping("/upload")
    public Map<String, Object> enviar(@RequestParam(value = "photo", required = false) MultipartFile arquivo,
                                      HttpServletRequest req) throws IOException {
        Sessao.exigirLogin(req);
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ApiException(400, "Selecione uma imagem.");
        }
        String extensao = FORMATOS.get(String.valueOf(arquivo.getContentType()).toLowerCase());
        if (extensao == null) {
            throw new ApiException(400, "Formato não permitido. Use JPG, PNG, WEBP ou GIF.");
        }
        byte[] bytes = new byte[8];
        aleatorio.nextBytes(bytes);
        String nome = System.currentTimeMillis() + "-" + HexFormat.of().formatHex(bytes) + extensao;
        Path destino = NucleoVivaApplication.PASTA_UPLOADS.resolve(nome);
        try (InputStream entrada = arquivo.getInputStream()) {
            Files.copy(entrada, destino);
        }
        return Map.of("ok", true, "url", "/uploads/" + nome);
    }

    /** POST /api/photos — adiciona uma foto já enviada à galeria. */
    @PostMapping("/photos")
    public Map<String, Object> adicionarNaGaleria(@RequestBody(required = false) Map<String, Object> d,
                                                  HttpServletRequest req) {
        Sessao.exigirLogin(req);
        String imagem = Texto.campo(d, "image", 500);
        if (imagem.isEmpty()) {
            throw new ApiException(400, "Envie uma foto primeiro.");
        }
        jdbc.update("INSERT INTO photos(title,image,category) VALUES(?,?,?)",
            Texto.campo(d, "title", 160), imagem, Texto.campo(d, "category", 120));
        return Map.of("ok", true);
    }

    /** DELETE /api/photos/{id} — remove a foto da galeria e apaga o arquivo. */
    @DeleteMapping("/photos/{id}")
    public Map<String, Object> excluir(@PathVariable long id, HttpServletRequest req) {
        Sessao.exigirLogin(req);
        List<String> imagens = jdbc.queryForList("SELECT image FROM photos WHERE id=?", String.class, id);
        jdbc.update("DELETE FROM photos WHERE id=?", id);
        if (!imagens.isEmpty()) {
            apagarArquivo(imagens.get(0));
        }
        return Map.of("ok", true);
    }

    /** Apaga somente arquivos que estão dentro da pasta uploads/. */
    private void apagarArquivo(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        Path pasta = NucleoVivaApplication.PASTA_UPLOADS.normalize();
        Path arquivo = pasta.resolve(Path.of(url).getFileName().toString()).normalize();
        if (!arquivo.startsWith(pasta)) {
            return;
        }
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException e) {
            LOG.warn("Não foi possível apagar {}", arquivo, e);
        }
    }
}

package br.com.nviva;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

/**
 * Ponto de partida do site Núcleo Viva.
 * Para iniciar: no VS Code, clique em "Run" acima do método main
 * ou execute o arquivo iniciar.cmd.
 */
@SpringBootApplication
public class NucleoVivaApplication {

    /** Pasta do banco de dados (na hospedagem, pode ser trocada pela variável DATA_DIR). */
    public static final Path PASTA_DADOS = pasta("DATA_DIR", "data");
    /** Pasta onde ficam as fotos enviadas pela área administrativa (variável UPLOAD_DIR). */
    public static final Path PASTA_UPLOADS = pasta("UPLOAD_DIR", "uploads");

    private static Path pasta(String variavel, String padrao) {
        String valor = System.getenv(variavel);
        return Path.of(valor == null || valor.isBlank() ? padrao : valor).toAbsolutePath();
    }

    @Value("${server.port:3000}")
    private int porta;

    public static void main(String[] args) throws IOException {
        Files.createDirectories(PASTA_DADOS);
        Files.createDirectories(PASTA_UPLOADS);
        SpringApplication.run(NucleoVivaApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void siteNoAr() {
        System.out.println();
        System.out.println("==============================================");
        System.out.println(" Nucleo Viva disponivel em http://localhost:" + porta);
        System.out.println("==============================================");
    }
}

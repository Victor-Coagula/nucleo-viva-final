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

    /** Pasta do banco de dados. */
    public static final Path PASTA_DADOS = Path.of("data").toAbsolutePath();
    /** Pasta onde ficam as fotos enviadas pela área administrativa. */
    public static final Path PASTA_UPLOADS = Path.of("uploads").toAbsolutePath();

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

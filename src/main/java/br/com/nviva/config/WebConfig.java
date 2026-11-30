package br.com.nviva.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import br.com.nviva.NucleoVivaApplication;

/** Configurações gerais: onde ficam as fotos enviadas e como as senhas são protegidas. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** As fotos enviadas ficam na pasta uploads/ e aparecem no site em /uploads/nome-do-arquivo. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String pasta = NucleoVivaApplication.PASTA_UPLOADS.toUri().toString();
        if (!pasta.endsWith("/")) {
            pasta = pasta + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(pasta);
    }

    /** Senhas guardadas com BCrypt (custo 12). */
    @Bean
    public BCryptPasswordEncoder codificadorDeSenha() {
        return new BCryptPasswordEncoder(12);
    }
}

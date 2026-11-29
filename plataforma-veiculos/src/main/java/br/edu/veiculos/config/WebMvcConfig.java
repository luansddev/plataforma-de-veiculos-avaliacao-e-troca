package br.edu.veiculos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Mapeamento de recursos estáticos e páginas HTML para permitir acesso direto ao Front-end
 * tanto via servidor estático (Live Server) quanto pelo próprio Spring Boot.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/");
        registry.addResourceHandler("/templates/**")
                .addResourceLocations("classpath:/templates/");
        registry.addResourceHandler("/publico/**")
                .addResourceLocations("classpath:/templates/publico/");
        registry.addResourceHandler("/usuario/**")
                .addResourceLocations("classpath:/templates/usuario/");
        registry.addResourceHandler("/gestor/**")
                .addResourceLocations("classpath:/templates/gestor/");
    }

    @Override
    public void addViewControllers(@NonNull ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/templates/publico/index.html");
    }
}

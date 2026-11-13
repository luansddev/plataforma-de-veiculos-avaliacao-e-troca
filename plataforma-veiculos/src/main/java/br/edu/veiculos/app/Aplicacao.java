package br.edu.veiculos.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Ponto de entrada da aplicação back-end Spring Boot da Plataforma de Veículos com Avaliação e Troca.
 */
@SpringBootApplication(scanBasePackages = "br.edu.veiculos")
@EntityScan(basePackages = "br.edu.veiculos.model")
@EnableJpaRepositories(basePackages = "br.edu.veiculos.repository")
public class Aplicacao {

    public static void main(String[] args) {
        SpringApplication.run(Aplicacao.class, args);
    }
}

package br.edu.veiculos.repository;

import br.edu.veiculos.model.Parametro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link Parametro}.
 */
@Repository
public interface ParametroRepository extends JpaRepository<Parametro, Long> {

    Optional<Parametro> findByChaveIgnoreCase(String chave);

    boolean existsByChaveIgnoreCase(String chave);
}

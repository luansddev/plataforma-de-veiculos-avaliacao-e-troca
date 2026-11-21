package br.edu.veiculos.repository;

import br.edu.veiculos.model.CacheFipe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link CacheFipe}.
 */
@Repository
public interface CacheFipeRepository extends JpaRepository<CacheFipe, Long> {

    Optional<CacheFipe> findByChaveIgnoreCase(String chave);
}

package br.edu.veiculos.repository;

import br.edu.veiculos.model.Marca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link Marca}.
 */
@Repository
public interface MarcaRepository extends JpaRepository<Marca, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    Optional<Marca> findByNomeIgnoreCase(String nome);

    List<Marca> findByAtivaTrue();
}

